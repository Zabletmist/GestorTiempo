package com.zabletmist.gestortiempo.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.zabletmist.gestortiempo.data.Registro
import com.zabletmist.gestortiempo.dominio.*
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.YearMonth

private sealed interface Editor {
    data object Nuevo : Editor
    data class Existente(val registro: Registro) : Editor
    data class Cronometro(val minutos: Int) : Editor
}

@Composable
fun PestanaInicio(vm: MainViewModel, snack: SnackbarHostState) {
    val estado by vm.estado.collectAsStateWithLifecycle()
    val inicio by vm.inicioCronometro.collectAsStateWithLifecycle()
    val pedirTerminar by vm.pedirTerminar.collectAsStateWithLifecycle()
    val primerMes by vm.primerMes.collectAsStateWithLifecycle()
    val contexto = LocalContext.current
    val scope = rememberCoroutineScope()
    var editor by remember { mutableStateOf<Editor?>(null) }
    var ajustesAbiertos by remember { mutableStateOf(false) }
    var confirmarDescarte by remember { mutableStateOf(false) }

    // El widget pidió terminar la salida en curso.
    LaunchedEffect(pedirTerminar, inicio) {
        if (pedirTerminar) {
            inicio?.let { editor = Editor.Cronometro(minutosDesde(it)) }
            vm.consumirTerminar()
        }
    }

    fun aviso(texto: String) {
        scope.launch {
            snack.currentSnackbarData?.dismiss()
            snack.showSnackbar(texto)
        }
    }

    fun copiarResumen() {
        val cb = contexto.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        cb.setPrimaryClip(ClipData.newPlainText("Resumen", resumenTexto(estado)))
        aviso("Resumen copiado, listo para pegar")
    }

    fun compartirResumen() {
        val envio = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, resumenTexto(estado))
        }
        contexto.startActivity(Intent.createChooser(envio, "Compartir resumen"))
    }

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 120.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            item { Encabezado(estado.nombre) { ajustesAbiertos = true } }
            item {
                SelectorTitulo(
                    texto = remember(estado.mes) { nombreMes(estado.mes).replaceFirstChar { it.uppercase() } },
                    puedeAvanzar = !estado.esMesActual,
                    puedeRetroceder = estado.mes > primerMes,
                    onAnterior = vm::mesAnterior,
                    onSiguiente = vm::mesSiguiente,
                )
            }
            item {
                TarjetaTotal(
                    minutos = estado.totalMinutos,
                    registros = estado.registros.size,
                    dias = estado.diasActivos,
                    onCopiar = ::copiarResumen,
                    onCompartir = ::compartirResumen,
                )
            }
            item { TarjetaMeta(estado) { ajustesAbiertos = true } }
            if (estado.esMesActual) {
                item {
                    TarjetaCronometro(
                        inicio = inicio,
                        onIniciar = vm::iniciarCronometro,
                        onTerminar = { minutos -> editor = Editor.Cronometro(minutos) },
                        onDescartar = { confirmarDescarte = true },
                    )
                }
            }
            item {
                TarjetaCursos(
                    cantidad = estado.cursos,
                    onMenos = { vm.cambiarCursos(-1) },
                    onMas = { vm.cambiarCursos(1) },
                )
            }
            item {
                Text(
                    "Registros",
                    style = MaterialTheme.typography.titleMedium,
                    color = P.acento,
                    modifier = Modifier.padding(top = 8.dp),
                )
            }
            if (estado.registros.isEmpty()) {
                item {
                    Text(
                        if (estado.esMesActual) "Aún no hay registros este mes.\nToca «Agregar tiempo» para empezar."
                        else "No hay registros en este mes.",
                        color = P.tenue,
                        style = MaterialTheme.typography.bodyMedium,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp),
                    )
                }
            }
            items(estado.registros, key = { it.id }) { registro ->
                FilaRegistro(
                    registro = registro,
                    onEditar = { editor = Editor.Existente(registro) },
                    onBorrar = {
                        vm.borrar(registro)
                        scope.launch {
                            snack.currentSnackbarData?.dismiss()
                            val r = snack.showSnackbar(
                                "Registro eliminado",
                                actionLabel = "Deshacer",
                                duration = SnackbarDuration.Short,
                            )
                            if (r == SnackbarResult.ActionPerformed) vm.restaurar(registro)
                        }
                    },
                )
            }
        }

        ExtendedFloatingActionButton(
            onClick = { editor = Editor.Nuevo },
            modifier = Modifier.align(Alignment.BottomEnd).padding(20.dp),
            containerColor = P.morado,
            contentColor = Color.White,
            shape = RoundedCornerShape(20.dp),
            icon = { Icon(Icons.Default.Add, contentDescription = null) },
            text = { Text("Agregar tiempo", fontSize = 19.sp, fontWeight = FontWeight.SemiBold) },
        )
    }

    editor?.let { e ->
        val hoy = LocalDate.now()
        val (titulo, minutos, fecha) = when (e) {
            Editor.Nuevo -> Triple("Agregar tiempo", 0, hoy)
            is Editor.Existente -> Triple("Editar registro", e.registro.minutos, LocalDate.ofEpochDay(e.registro.fecha))
            is Editor.Cronometro -> Triple("Salida terminada", e.minutos, hoy)
        }
        HojaTiempo(
            titulo = titulo,
            minutosIniciales = minutos,
            fechaInicial = fecha,
            onGuardar = { m, f ->
                when (e) {
                    Editor.Nuevo -> vm.agregar(m, f)
                    is Editor.Existente -> vm.editar(e.registro, m, f)
                    is Editor.Cronometro -> {
                        vm.agregar(m, f)
                        vm.limpiarCronometro()
                    }
                }
                vm.irAMes(YearMonth.from(f))
                editor = null
            },
            onCerrar = { editor = null },
        )
    }

    if (ajustesAbiertos) {
        HojaAjustes(
            ajustes = estado.ajustes,
            vm = vm,
            onAviso = ::aviso,
            onCerrar = { ajustesAbiertos = false },
        )
    }

    if (confirmarDescarte) {
        AlertDialog(
            onDismissRequest = { confirmarDescarte = false },
            containerColor = P.superficie,
            title = { Text("¿Descartar la salida?", style = MaterialTheme.typography.titleMedium) },
            text = { Text("Se borrará el tiempo contado y no se guardará.", style = MaterialTheme.typography.bodyMedium) },
            confirmButton = {
                TextButton(onClick = { vm.limpiarCronometro(); confirmarDescarte = false }) {
                    Text("Descartar", color = P.peligro, fontSize = 18.sp)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmarDescarte = false }) {
                    Text("Seguir contando", color = P.tenue, fontSize = 18.sp)
                }
            },
        )
    }
}

@Composable
private fun Encabezado(nombre: String, onAjustes: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text("Predicación", style = MaterialTheme.typography.headlineMedium)
            Text(
                if (nombre.isBlank()) "Tu tiempo, en orden" else "Hola, $nombre",
                color = P.tenue,
                style = MaterialTheme.typography.bodyMedium,
            )
        }
        IconButton(
            onClick = onAjustes,
            modifier = Modifier.size(52.dp),
            colors = IconButtonDefaults.iconButtonColors(containerColor = P.superficie, contentColor = P.acento),
        ) { Icon(Icons.Default.Settings, contentDescription = "Ajustes", modifier = Modifier.size(28.dp)) }
    }
}
