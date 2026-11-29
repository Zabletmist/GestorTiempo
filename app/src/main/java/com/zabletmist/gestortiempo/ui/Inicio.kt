package com.zabletmist.gestortiempo.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.zabletmist.gestortiempo.data.Registro
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.YearMonth

private fun resumenTexto(e: Estado): String {
    val nombre = if (e.nombre.isBlank()) "" else "${e.nombre} — "
    return "$nombre${nombreMes(e.mes)}\n" +
        "Tiempo: ${formatear(e.totalMinutos)}\n" +
        "Cursos bíblicos: ${e.cursos}"
}

/** Cuántas salidas quedan este mes según los días elegidos (hoy cuenta si aún no hay registro hoy). */
private fun salidasRestantes(e: Estado): Int {
    val hoy = LocalDate.now()
    val hoyYaRegistrado = e.registros.any { it.fecha == hoy.toEpochDay() }
    var cuenta = 0
    var d = hoy
    val fin = e.mes.atEndOfMonth()
    while (!d.isAfter(fin)) {
        val esHoyHecho = d == hoy && hoyYaRegistrado
        if (d.dayOfWeek.value in e.ajustes.dias && !esHoyHecho) cuenta++
        d = d.plusDays(1)
    }
    return cuenta
}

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
                    texto = nombreMes(estado.mes).replaceFirstChar { it.uppercase() },
                    puedeAvanzar = !estado.esMesActual,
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

@Composable
private fun TarjetaTotal(
    minutos: Int,
    registros: Int,
    dias: Int,
    onCopiar: () -> Unit,
    onCompartir: () -> Unit,
) {
    val animado by animateIntAsState(minutos, label = "total")
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(28.dp))
            .background(DegradadoHero)
            .padding(24.dp),
    ) {
        Column {
            Text(
                "TIEMPO DEL MES",
                color = Color.White.copy(alpha = 0.75f),
                fontSize = 15.sp,
                letterSpacing = 1.5.sp,
                fontWeight = FontWeight.SemiBold,
            )
            Spacer(Modifier.height(6.dp))
            Text(formatear(animado), color = Color.White, fontSize = 52.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(4.dp))
            Text(
                "$registros ${if (registros == 1) "registro" else "registros"} · " +
                    "$dias ${if (dias == 1) "día" else "días"} de actividad",
                color = Color.White.copy(alpha = 0.85f),
                style = MaterialTheme.typography.bodyMedium,
            )
            Spacer(Modifier.height(18.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                BotonTarjeta("Copiar", onCopiar, Modifier.weight(1f))
                BotonTarjeta("Compartir", onCompartir, Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun BotonTarjeta(texto: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Button(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 14.dp),
        colors = ButtonDefaults.buttonColors(containerColor = Color.White.copy(alpha = 0.2f), contentColor = Color.White),
    ) { Text(texto, fontSize = 19.sp, fontWeight = FontWeight.SemiBold) }
}

@Composable
private fun TarjetaMeta(estado: Estado, onConfigurar: () -> Unit) {
    val meta = estado.ajustes.metaHoras
    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = P.superficie),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            if (meta <= 0) {
                Text("Meta mensual", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(4.dp))
                Text(
                    "Define cuántas horas quieres hacer y qué días sales. Te diré cómo vas.",
                    color = P.tenue,
                    style = MaterialTheme.typography.bodyMedium,
                )
                Spacer(Modifier.height(14.dp))
                Button(
                    onClick = onConfigurar,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = P.morado, contentColor = Color.White),
                    contentPadding = PaddingValues(horizontal = 22.dp, vertical = 14.dp),
                ) { Text("Definir meta", fontSize = 19.sp, fontWeight = FontWeight.SemiBold) }
                return@Column
            }

            val metaMin = meta * 60
            val total = estado.totalMinutos
            val falta = (metaMin - total).coerceAtLeast(0)
            val avance = (total.toFloat() / metaMin).coerceIn(0f, 1f)

            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Meta del mes", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                Text("${(avance * 100).toInt()}%", style = MaterialTheme.typography.titleMedium, color = P.acento)
            }
            Spacer(Modifier.height(12.dp))
            LinearProgressIndicator(
                progress = { avance },
                modifier = Modifier.fillMaxWidth().height(14.dp).clip(RoundedCornerShape(50)),
                color = P.acento,
                trackColor = P.superficieAlta,
                strokeCap = StrokeCap.Round,
            )
            Spacer(Modifier.height(10.dp))
            Text("${formatear(total)} de $meta h", style = MaterialTheme.typography.bodyMedium, color = P.tenue)
            Spacer(Modifier.height(8.dp))

            val mensaje: String = when {
                falta == 0 -> "¡Meta cumplida!"
                !estado.esMesActual -> "Faltaron ${formatear(falta)}."
                estado.ajustes.dias.isEmpty() ->
                    "Faltan ${formatear(falta)}. Elige los días en que sales para calcular tu ritmo."
                else -> {
                    val salidas = salidasRestantes(estado)
                    if (salidas == 0) {
                        "Faltan ${formatear(falta)}, pero no te quedan salidas este mes con tus días."
                    } else {
                        val porSalida = (falta + salidas - 1) / salidas
                        "Faltan ${formatear(falta)}. Te quedan $salidas " +
                            "${if (salidas == 1) "salida" else "salidas"}: " +
                            "unos ${formatear(porSalida)} en cada una."
                    }
                }
            }
            Text(mensaje, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
        }
    }
}

@Composable
private fun TarjetaCronometro(
    inicio: Long?,
    onIniciar: () -> Unit,
    onTerminar: (Int) -> Unit,
    onDescartar: () -> Unit,
) {
    var ahora by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(inicio) {
        while (inicio != null) {
            ahora = System.currentTimeMillis()
            delay(1000)
        }
    }

    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = P.superficie),
        border = if (inicio != null) BorderStroke(2.dp, P.acento) else null,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(20.dp).fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            if (inicio == null) {
                Text("Cronómetro", style = MaterialTheme.typography.titleMedium)
                Text("Cuenta el tiempo mientras predicas.", color = P.tenue, style = MaterialTheme.typography.bodyMedium)
                Spacer(Modifier.height(14.dp))
                Button(
                    onClick = onIniciar,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth().height(60.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = P.morado, contentColor = Color.White),
                ) { Text("Iniciar salida", fontSize = 20.sp, fontWeight = FontWeight.Bold) }
            } else {
                Text("Salida en curso", style = MaterialTheme.typography.bodyMedium, color = P.acento)
                Text(reloj(ahora - inicio), fontSize = 48.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(14.dp))
                Button(
                    onClick = { onTerminar(minutosDesde(inicio)) },
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth().height(60.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = P.morado, contentColor = Color.White),
                ) { Text("Terminar y guardar", fontSize = 20.sp, fontWeight = FontWeight.Bold) }
                TextButton(onClick = onDescartar) { Text("Descartar", color = P.peligro, fontSize = 18.sp) }
            }
        }
    }
}

@Composable
private fun TarjetaCursos(cantidad: Int, onMenos: () -> Unit, onMas: () -> Unit) {
    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = P.superficie),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Cursos bíblicos", style = MaterialTheme.typography.titleMedium)
                Text("Que diriges este mes", color = P.tenue, style = MaterialTheme.typography.bodySmall)
            }
            BotonRedondo("−", onMenos)
            Text(
                "$cantidad",
                fontSize = 30.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                modifier = Modifier.width(56.dp),
            )
            BotonRedondo("+", onMas)
        }
    }
}

@Composable
private fun FilaRegistro(registro: Registro, onEditar: () -> Unit, onBorrar: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(P.superficie)
            .clickable(onClick = onEditar)
            .padding(start = 18.dp, top = 6.dp, bottom = 6.dp, end = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(fechaCorta(registro.fecha), color = P.tenue, style = MaterialTheme.typography.bodySmall)
            Text(formatear(registro.minutos), style = MaterialTheme.typography.titleMedium)
        }
        IconButton(onClick = onEditar, modifier = Modifier.size(52.dp)) {
            Icon(Icons.Default.Edit, contentDescription = "Editar", tint = P.acento)
        }
        IconButton(onClick = onBorrar, modifier = Modifier.size(52.dp)) {
            Icon(Icons.Default.Delete, contentDescription = "Borrar", tint = P.peligro)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HojaTiempo(
    titulo: String,
    minutosIniciales: Int,
    fechaInicial: LocalDate,
    onGuardar: (Int, LocalDate) -> Unit,
    onCerrar: () -> Unit,
) {
    var total by remember { mutableIntStateOf(minutosIniciales) }
    var fecha by remember { mutableStateOf(fechaInicial) }
    var elegirFecha by remember { mutableStateOf(false) }
    val hoy = LocalDate.now()
    val ayer = hoy.minusDays(1)
    val maximo = 24 * 60 - 1

    fun cambiar(delta: Int) { total = (total + delta).coerceIn(0, maximo) }

    ModalBottomSheet(
        onDismissRequest = onCerrar,
        containerColor = P.superficie,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 24.dp)
                .padding(bottom = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(titulo, style = MaterialTheme.typography.titleMedium, color = P.tenue)
            Spacer(Modifier.height(8.dp))
            Text(formatear(total), fontSize = 46.sp, fontWeight = FontWeight.Bold, color = P.acento)
            Spacer(Modifier.height(16.dp))

            Text("¿Qué día?", style = MaterialTheme.typography.bodyMedium, color = P.tenue)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ChipOpcion("Hoy", fecha == hoy) { fecha = hoy }
                ChipOpcion("Ayer", fecha == ayer) { fecha = ayer }
                val otro = fecha != hoy && fecha != ayer
                ChipOpcion(if (otro) fechaCorta(fecha) else "Otro día", otro) { elegirFecha = true }
            }

            Spacer(Modifier.height(16.dp))
            FilaAjuste("Horas", "${total / 60}", onMenos = { cambiar(-60) }, onMas = { cambiar(60) })
            Spacer(Modifier.height(12.dp))
            FilaAjuste("Minutos", "${total % 60}", onMenos = { cambiar(-5) }, onMas = { cambiar(5) })
            Spacer(Modifier.height(16.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ChipAccion("+15 min") { cambiar(15) }
                ChipAccion("+30 min") { cambiar(30) }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ChipAccion("+1 h") { cambiar(60) }
                ChipAccion("Poner en cero") { total = 0 }
            }
            Spacer(Modifier.height(24.dp))
            Button(
                onClick = { onGuardar(total, fecha) },
                enabled = total > 0,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth().height(60.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = P.morado,
                    contentColor = Color.White,
                    disabledContainerColor = P.superficieAlta,
                    disabledContentColor = P.tenue,
                ),
            ) { Text("Guardar", fontWeight = FontWeight.Bold, fontSize = 20.sp) }
        }
    }

    if (elegirFecha) {
        DialogoFecha(
            inicial = fecha,
            permitir = { !it.isAfter(hoy) },
            onElegir = { fecha = it },
            onCerrar = { elegirFecha = false },
        )
    }
}
