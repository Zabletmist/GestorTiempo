package com.zabletmist.gestortiempo.ui

import com.zabletmist.gestortiempo.dominio.*
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.zabletmist.gestortiempo.data.Revisita
import kotlinx.coroutines.launch
import java.time.LocalDate

private sealed interface EditorRevisita {
    data object Nueva : EditorRevisita
    data class Existente(val revisita: Revisita) : EditorRevisita
}

/** Texto y si es urgente (hoy o atrasada) para la próxima visita. */
private fun textoProxima(proxima: Long): Pair<String, Boolean> {
    val dias = proxima - LocalDate.now().toEpochDay()
    return when {
        dias < 0 -> "Atrasada: ${fechaCorta(proxima)}" to true
        dias == 0L -> "Visitar HOY" to true
        dias == 1L -> "Visitar mañana" to false
        else -> "Visitar el ${fechaCorta(proxima)}" to false
    }
}

@Composable
fun PestanaRevisitas(vm: MainViewModel, snack: SnackbarHostState) {
    val lista by vm.revisitas.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    var editor by remember { mutableStateOf<EditorRevisita?>(null) }
    var soloEstudios by remember { mutableStateOf(false) }

    val cantidadEstudios = remember(lista) { lista.count { it.estudio } }
    val visibles = remember(lista, soloEstudios) {
        if (soloEstudios) lista.filter { it.estudio } else lista
    }

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 120.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item {
                Column {
                    Text("Revisitas", style = MaterialTheme.typography.headlineMedium)
                    Text(
                        "${lista.size} ${if (lista.size == 1) "persona" else "personas"} · " +
                            "${cantidadEstudios} ${if (cantidadEstudios == 1) "estudio" else "estudios"}",
                        color = P.tenue,
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ChipOpcion("Todas", !soloEstudios) { soloEstudios = false }
                    ChipOpcion("Estudios bíblicos", soloEstudios) { soloEstudios = true }
                }
            }
            if (visibles.isEmpty()) {
                item {
                    Text(
                        if (lista.isEmpty()) "Aún no tienes revisitas.\nToca «Nueva revisita» para anotar a alguien."
                        else "No hay estudios bíblicos anotados.",
                        color = P.tenue,
                        style = MaterialTheme.typography.bodyMedium,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth().padding(vertical = 32.dp),
                    )
                }
            }
            items(visibles, key = { it.id }) { r ->
                TarjetaRevisita(
                    r = r,
                    onEditar = { editor = EditorRevisita.Existente(r) },
                    onVisitada = {
                        vm.marcarVisitada(r)
                        scope.launch {
                            snack.currentSnackbarData?.dismiss()
                            snack.showSnackbar("Visita anotada. Pon la próxima fecha si quieres.")
                        }
                    },
                    onBorrar = {
                        vm.borrarRevisita(r)
                        scope.launch {
                            snack.currentSnackbarData?.dismiss()
                            val res = snack.showSnackbar(
                                "Revisita eliminada",
                                actionLabel = "Deshacer",
                                duration = SnackbarDuration.Short,
                            )
                            if (res == SnackbarResult.ActionPerformed) vm.guardarRevisita(r)
                        }
                    },
                )
            }
        }

        ExtendedFloatingActionButton(
            onClick = { editor = EditorRevisita.Nueva },
            modifier = Modifier.align(Alignment.BottomEnd).padding(20.dp),
            containerColor = P.morado,
            contentColor = Color.White,
            shape = RoundedCornerShape(20.dp),
            icon = { Icon(Icons.Default.Add, contentDescription = null) },
            text = { Text("Nueva revisita", fontSize = 19.sp, fontWeight = FontWeight.SemiBold) },
        )
    }

    editor?.let { e ->
        HojaRevisita(
            inicial = (e as? EditorRevisita.Existente)?.revisita,
            onGuardar = { vm.guardarRevisita(it); editor = null },
            onCerrar = { editor = null },
        )
    }
}

@Composable
private fun TarjetaRevisita(r: Revisita, onEditar: () -> Unit, onVisitada: () -> Unit, onBorrar: () -> Unit) {
    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = P.superficie),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(start = 20.dp, end = 8.dp, top = 16.dp, bottom = 12.dp)) {
            Row(verticalAlignment = Alignment.Top) {
                Column(modifier = Modifier.weight(1f).padding(top = 4.dp)) {
                    Text(r.nombre, style = MaterialTheme.typography.titleMedium)
                    if (r.estudio) {
                        Text("Estudio bíblico", color = P.acento, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                    }
                    if (r.direccion.isNotBlank()) {
                        Text(r.direccion, color = P.tenue, style = MaterialTheme.typography.bodyMedium)
                    }
                }
                IconButton(onClick = onEditar, modifier = Modifier.size(52.dp)) {
                    Icon(Icons.Default.Edit, contentDescription = "Editar", tint = P.acento)
                }
                IconButton(onClick = onBorrar, modifier = Modifier.size(52.dp)) {
                    Icon(Icons.Default.Delete, contentDescription = "Borrar", tint = P.peligro)
                }
            }
            if (r.nota.isNotBlank()) {
                Spacer(Modifier.height(4.dp))
                Text(r.nota, style = MaterialTheme.typography.bodyMedium, maxLines = 3, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(end = 12.dp))
            }
            Spacer(Modifier.height(8.dp))
            r.proxima?.let { p ->
                val (texto, urgente) = textoProxima(p)
                Text(
                    texto,
                    color = if (urgente) P.peligro else P.acento,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                )
            }
            r.ultima?.let {
                Text("Última visita: ${fechaCorta(it)}", color = P.tenue, style = MaterialTheme.typography.bodySmall)
            }
            Spacer(Modifier.height(10.dp))
            OutlinedButton(
                onClick = onVisitada,
                shape = RoundedCornerShape(14.dp),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
            ) { Text("Visité hoy", fontSize = 18.sp, fontWeight = FontWeight.SemiBold, color = P.acento) }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun HojaRevisita(inicial: Revisita?, onGuardar: (Revisita) -> Unit, onCerrar: () -> Unit) {
    var nombre by remember { mutableStateOf(inicial?.nombre ?: "") }
    var direccion by remember { mutableStateOf(inicial?.direccion ?: "") }
    var nota by remember { mutableStateOf(inicial?.nota ?: "") }
    var proxima by remember { mutableStateOf(inicial?.proxima) }
    var estudio by remember { mutableStateOf(inicial?.estudio ?: false) }
    var elegirFecha by remember { mutableStateOf(false) }
    val hoy = LocalDate.now()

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
                .padding(bottom = 24.dp),
        ) {
            Text(
                if (inicial == null) "Nueva revisita" else "Editar revisita",
                style = MaterialTheme.typography.headlineMedium,
            )
            Spacer(Modifier.height(16.dp))

            OutlinedTextField(
                value = nombre,
                onValueChange = { nombre = it.take(Limites.NOMBRE_REVISITA_MAX) },
                label = { Text("Nombre", fontSize = 16.sp) },
                singleLine = true,
                textStyle = MaterialTheme.typography.bodyLarge,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(12.dp))
            OutlinedTextField(
                value = direccion,
                onValueChange = { direccion = it.take(Limites.DIRECCION_MAX) },
                label = { Text("Dirección o lugar", fontSize = 16.sp) },
                singleLine = true,
                textStyle = MaterialTheme.typography.bodyLarge,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(12.dp))
            OutlinedTextField(
                value = nota,
                onValueChange = { nota = it.take(Limites.NOTA_MAX) },
                label = { Text("Nota (qué hablaron, qué le interesó)", fontSize = 16.sp) },
                minLines = 2,
                maxLines = 5,
                textStyle = MaterialTheme.typography.bodyLarge,
                modifier = Modifier.fillMaxWidth(),
            )

            Spacer(Modifier.height(20.dp))
            Etiqueta("Próxima visita")
            Text(
                proxima?.let { fechaCorta(it) } ?: "Sin fecha",
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(bottom = 8.dp),
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                ChipOpcion("Mañana", proxima == hoy.plusDays(1).toEpochDay()) { proxima = hoy.plusDays(1).toEpochDay() }
                ChipOpcion("En una semana", proxima == hoy.plusDays(7).toEpochDay()) { proxima = hoy.plusDays(7).toEpochDay() }
                ChipOpcion("Elegir fecha", false) { elegirFecha = true }
                ChipOpcion("Sin fecha", proxima == null) { proxima = null }
            }

            Spacer(Modifier.height(20.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Estudio bíblico", style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold)
                    Text("Marca si ya estudian la Biblia con esta persona.", color = P.tenue, style = MaterialTheme.typography.bodySmall)
                }
                Switch(
                    checked = estudio,
                    onCheckedChange = { estudio = it },
                    colors = SwitchDefaults.colors(checkedTrackColor = P.morado, checkedThumbColor = Color.White),
                )
            }

            Spacer(Modifier.height(24.dp))
            Button(
                onClick = {
                    onGuardar(
                        (inicial ?: Revisita(nombre = "")).copy(
                            nombre = nombre.trim(),
                            direccion = direccion.trim(),
                            nota = nota.trim(),
                            proxima = proxima,
                            estudio = estudio,
                        ),
                    )
                },
                enabled = nombre.isNotBlank(),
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
            inicial = proxima?.let { LocalDate.ofEpochDay(it) } ?: hoy.plusDays(1),
            permitir = { !it.isBefore(hoy) },
            onElegir = { proxima = it.toEpochDay() },
            onCerrar = { elegirFecha = false },
        )
    }
}
