package com.zabletmist.gestortiempo.ui

import com.zabletmist.gestortiempo.dominio.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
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
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.zabletmist.gestortiempo.data.Revisita
import com.zabletmist.gestortiempo.data.Visita
import kotlinx.coroutines.launch
import java.time.LocalDate

private sealed interface EditorRevisita {
    data object Nueva : EditorRevisita
    data class Existente(val revisita: Revisita) : EditorRevisita
}

/** Cuántas visitas del historial se muestran de golpe; el resto, con «Ver más». */
private const val VISITAS_POR_PAGINA = 20

/** Texto y si es urgente (hoy o atrasada) para la próxima visita. [hoy] es un epochDay. */
private fun textoProxima(proxima: Long, hoy: Long): Pair<String, Boolean> {
    val dias = proxima - hoy
    return when {
        dias < 0 -> "Atrasada: ${fechaCorta(proxima)}" to true
        dias == 0L -> "Visitar HOY" to true
        dias == 1L -> "Visitar mañana" to false
        else -> "Visitar el ${fechaCorta(proxima)}" to false
    }
}

private fun mensajeVacio(hayRevisitas: Boolean, filtro: FiltroRevisitas, consulta: String): String = when {
    !hayRevisitas -> "Aún no tienes revisitas.\nToca «Nueva revisita» para anotar a alguien."
    consulta.isNotBlank() -> "Nadie coincide con la búsqueda."
    else -> when (filtro) {
        FiltroRevisitas.TODAS -> "Aún no tienes revisitas."
        FiltroRevisitas.PENDIENTES -> "No tienes visitas pendientes."
        FiltroRevisitas.ATRASADAS -> "No tienes visitas atrasadas."
        FiltroRevisitas.HOY -> "No tienes visitas para hoy."
        FiltroRevisitas.ESTUDIOS -> "No hay estudios bíblicos anotados."
        FiltroRevisitas.SIN_FECHA -> "Todas tus revisitas tienen próxima fecha."
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PestanaRevisitas(vm: MainViewModel, snack: SnackbarHostState) {
    val cargada by vm.revisitas.collectAsStateWithLifecycle()
    val hoy by vm.hoy.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    var editor by remember { mutableStateOf<EditorRevisita?>(null) }
    var detalleId by remember { mutableStateOf<Long?>(null) }
    var filtro by remember { mutableStateOf(FiltroRevisitas.TODAS) }
    var consulta by remember { mutableStateOf("") }

    // null = todavía cargando: así no se parpadea «Aún no tienes revisitas» al entrar por primera vez.
    val lista = cargada ?: emptyList()
    val cantidadEstudios = remember(lista) { lista.count { it.estudio } }
    val resumen = remember(lista, hoy) { resumenPanel(lista, hoy) }
    val visibles = remember(lista, hoy, filtro, consulta) { filtrarRevisitas(lista, filtro, consulta, hoy) }
    val detalle = detalleId?.let { id -> lista.firstOrNull { it.id == id } }

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 120.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item(key = "cabecera") {
                Column {
                    Text("Revisitas", style = MaterialTheme.typography.headlineMedium)
                    Text(
                        "${lista.size} ${if (lista.size == 1) "persona" else "personas"} · " +
                            "$cantidadEstudios ${if (cantidadEstudios == 1) "estudio" else "estudios"}",
                        color = P.tenue,
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }
            item(key = "panel") { PanelResumen(resumen) }
            item(key = "busqueda") {
                OutlinedTextField(
                    value = consulta,
                    onValueChange = { consulta = it.take(Limites.BUSQUEDA_MAX) },
                    label = { Text("Buscar por nombre, dirección o nota", fontSize = 16.sp) },
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyLarge,
                    trailingIcon = if (consulta.isNotEmpty()) {
                        {
                            IconButton(onClick = { consulta = "" }) {
                                Icon(Icons.Default.Close, contentDescription = "Borrar búsqueda")
                            }
                        }
                    } else {
                        null
                    },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            item(key = "filtros") {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    FiltroRevisitas.values().forEach { f ->
                        ChipOpcion(f.etiqueta, filtro == f) { filtro = f }
                    }
                }
            }
            if (cargada != null && visibles.isEmpty()) {
                item(key = "vacio") {
                    Text(
                        mensajeVacio(lista.isNotEmpty(), filtro, consulta),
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
                    hoy = hoy,
                    onAbrir = { detalleId = r.id },
                    onEditar = { editor = EditorRevisita.Existente(r) },
                    onVisitada = {
                        vm.registrarVisita(r.id, LocalDate.now(), "")
                        scope.launch {
                            snack.currentSnackbarData?.dismiss()
                            snack.showSnackbar(
                                if (r.proxima != null && r.proxima > hoy) {
                                    "Visita anotada. Se conserva la próxima fecha."
                                } else {
                                    "Visita anotada. Pon la próxima fecha si quieres."
                                },
                            )
                        }
                    },
                    onBorrar = {
                        scope.launch {
                            // Espera a que el borrado y la copia para Deshacer terminen antes de mostrar el aviso.
                            vm.borrarRevisita(r)
                            snack.currentSnackbarData?.dismiss()
                            var deshacer = false
                            try {
                                val res = snack.showSnackbar(
                                    "Revisita eliminada",
                                    actionLabel = "Deshacer",
                                    duration = SnackbarDuration.Short,
                                )
                                deshacer = res == SnackbarResult.ActionPerformed
                            } finally {
                                // Pase lo que pase (Deshacer, se cerró solo, lo tapó otro aviso o se cambió de
                                // pestaña) la copia temporal termina restaurada o descartada, nunca olvidada.
                                if (deshacer) vm.deshacerEliminacion(r.id) else vm.descartarEliminacion(r.id)
                            }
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

    detalle?.let { r ->
        HojaDetalleRevisita(
            r = r,
            vm = vm,
            hoy = hoy,
            onEditar = { editor = EditorRevisita.Existente(r); detalleId = null },
            onCerrar = { detalleId = null },
        )
    }
}

/** Atrasadas, para hoy y próximas, de un vistazo. */
@Composable
private fun PanelResumen(resumen: ResumenPanel) {
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
        CifraPanel("Atrasadas", resumen.atrasadas, if (resumen.atrasadas > 0) P.peligro else P.texto, Modifier.weight(1f))
        CifraPanel("Hoy", resumen.hoy, if (resumen.hoy > 0) P.acento else P.texto, Modifier.weight(1f))
        CifraPanel("Próximas", resumen.proximas, P.texto, Modifier.weight(1f))
    }
}

@Composable
private fun CifraPanel(etiqueta: String, valor: Int, color: Color, modifier: Modifier) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = P.superficie),
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text("$valor", fontSize = 32.sp, fontWeight = FontWeight.Bold, color = color)
            Text(etiqueta, color = P.tenue, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun TarjetaRevisita(
    r: Revisita,
    hoy: Long,
    onAbrir: () -> Unit,
    onEditar: () -> Unit,
    onVisitada: () -> Unit,
    onBorrar: () -> Unit,
) {
    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = P.superficie),
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).clickable(onClick = onAbrir),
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
                val (texto, urgente) = textoProxima(p, hoy)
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
            Row(verticalAlignment = Alignment.CenterVertically) {
                OutlinedButton(
                    onClick = onVisitada,
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
                ) { Text("Visité hoy", fontSize = 18.sp, fontWeight = FontWeight.SemiBold, color = P.acento) }
                TextButton(onClick = onAbrir) { Text("Historial", fontSize = 18.sp, color = P.tenue) }
            }
        }
    }
}

/** Ficha de la persona: nota general, próxima visita e historial con la nota de cada visita. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HojaDetalleRevisita(
    r: Revisita,
    vm: MainViewModel,
    hoy: Long,
    onEditar: () -> Unit,
    onCerrar: () -> Unit,
) {
    val flujo = remember(r.id) { vm.visitasDe(r.id) }
    val visitas by flujo.collectAsStateWithLifecycle<List<Visita>?>(initialValue = null)
    var registrando by remember { mutableStateOf(false) }
    var porBorrar by remember { mutableStateOf<Visita?>(null) }
    var mostrar by remember { mutableIntStateOf(VISITAS_POR_PAGINA) }
    val historial = visitas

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
            Text(r.nombre, style = MaterialTheme.typography.headlineMedium)
            if (r.estudio) {
                Text("Estudio bíblico", color = P.acento, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
            }
            if (r.direccion.isNotBlank()) {
                Text(r.direccion, color = P.tenue, style = MaterialTheme.typography.bodyMedium)
            }

            Spacer(Modifier.height(20.dp))
            Etiqueta("Nota general")
            Text(
                if (r.nota.isBlank()) "Sin nota general. Se escribe al editar los datos de la persona." else r.nota,
                color = if (r.nota.isBlank()) P.tenue else P.texto,
                style = MaterialTheme.typography.bodyLarge,
            )

            Spacer(Modifier.height(20.dp))
            Etiqueta("Próxima visita")
            val proxima = r.proxima
            if (proxima == null) {
                Text("Sin fecha", color = P.tenue, style = MaterialTheme.typography.bodyLarge)
            } else {
                val (texto, urgente) = textoProxima(proxima, hoy)
                Text(
                    texto,
                    color = if (urgente) P.peligro else P.acento,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.SemiBold,
                )
            }
            Spacer(Modifier.height(12.dp))
            OutlinedButton(onClick = onEditar, shape = RoundedCornerShape(14.dp)) {
                Text("Editar datos", fontSize = 18.sp, fontWeight = FontWeight.SemiBold, color = P.acento)
            }

            Spacer(Modifier.height(28.dp))
            Etiqueta("Historial de visitas")
            Text(
                "Cada visita tiene su propia nota, distinta de la nota general.",
                color = P.tenue,
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(bottom = 12.dp),
            )
            Button(
                onClick = { registrando = true },
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth().height(56.dp),
                colors = ButtonDefaults.buttonColors(containerColor = P.morado, contentColor = Color.White),
            ) { Text("Registrar visita", fontWeight = FontWeight.Bold, fontSize = 20.sp) }
            Spacer(Modifier.height(16.dp))

            if (historial != null) {
                if (historial.isEmpty()) {
                    Text("Aún no hay visitas anotadas.", color = P.tenue, style = MaterialTheme.typography.bodyMedium)
                } else {
                    historial.take(mostrar).forEach { v ->
                        key(v.id) { FilaVisita(v) { porBorrar = v } }
                    }
                    if (historial.size > mostrar) {
                        OutlinedButton(
                            onClick = { mostrar += VISITAS_POR_PAGINA },
                            shape = RoundedCornerShape(14.dp),
                        ) { Text("Ver más visitas", fontSize = 18.sp, color = P.acento) }
                    }
                }
            }
        }
    }

    if (registrando) {
        HojaRegistrarVisita(
            onGuardar = { fecha, nota ->
                vm.registrarVisita(r.id, fecha, nota)
                registrando = false
            },
            onCerrar = { registrando = false },
        )
    }

    porBorrar?.let { v ->
        AlertDialog(
            onDismissRequest = { porBorrar = null },
            containerColor = P.superficie,
            title = { Text("¿Borrar esta visita?", style = MaterialTheme.typography.titleMedium) },
            text = {
                Text(
                    "Se quitará la visita del ${fechaConAnio(v.fecha)} y su nota.",
                    style = MaterialTheme.typography.bodyMedium,
                )
            },
            confirmButton = {
                TextButton(onClick = { vm.borrarVisita(v); porBorrar = null }) {
                    Text("Borrar", color = P.peligro, fontSize = 18.sp)
                }
            },
            dismissButton = {
                TextButton(onClick = { porBorrar = null }) { Text("Cancelar", color = P.tenue, fontSize = 18.sp) }
            },
        )
    }
}

@Composable
private fun FilaVisita(v: Visita, onBorrar: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 8.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(P.superficieAlta)
            .padding(start = 16.dp, top = 8.dp, bottom = 8.dp, end = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(fechaConAnio(v.fecha), style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold)
            Text(
                if (v.nota.isBlank()) "Sin nota" else v.nota,
                color = if (v.nota.isBlank()) P.tenue else P.texto,
                style = MaterialTheme.typography.bodyMedium,
            )
        }
        IconButton(onClick = onBorrar, modifier = Modifier.size(52.dp)) {
            Icon(Icons.Default.Delete, contentDescription = "Borrar visita", tint = P.peligro)
        }
    }
}

/** Registrar una visita: fecha (hoy por defecto, o un día anterior) y la nota de ese encuentro. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HojaRegistrarVisita(onGuardar: (LocalDate, String) -> Unit, onCerrar: () -> Unit) {
    val hoy = LocalDate.now()
    val ayer = hoy.minusDays(1)
    var fecha by remember { mutableStateOf(hoy) }
    var nota by remember { mutableStateOf("") }
    var elegirFecha by remember { mutableStateOf(false) }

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
            Text("Registrar visita", style = MaterialTheme.typography.headlineMedium)
            Spacer(Modifier.height(16.dp))
            Etiqueta("¿Qué día fue?")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ChipOpcion("Hoy", fecha == hoy) { fecha = hoy }
                ChipOpcion("Ayer", fecha == ayer) { fecha = ayer }
                val otro = fecha != hoy && fecha != ayer
                ChipOpcion(if (otro) fechaCorta(fecha) else "Otro día", otro) { elegirFecha = true }
            }
            Spacer(Modifier.height(16.dp))
            OutlinedTextField(
                value = nota,
                onValueChange = { nota = it.take(Limites.NOTA_VISITA_MAX) },
                label = { Text("Nota de esta visita", fontSize = 16.sp) },
                minLines = 2,
                maxLines = 5,
                textStyle = MaterialTheme.typography.bodyLarge,
                modifier = Modifier.fillMaxWidth(),
            )
            Text(
                "Esta nota es solo de esta visita. La nota general se edita en los datos de la persona.",
                color = P.tenue,
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(top = 6.dp),
            )
            Spacer(Modifier.height(24.dp))
            Button(
                onClick = { onGuardar(fecha, nota) },
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth().height(60.dp),
                colors = ButtonDefaults.buttonColors(containerColor = P.morado, contentColor = Color.White),
            ) { Text("Guardar visita", fontWeight = FontWeight.Bold, fontSize = 20.sp) }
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
                label = { Text("Nota general (sobre la persona)", fontSize = 16.sp) },
                minLines = 2,
                maxLines = 5,
                textStyle = MaterialTheme.typography.bodyLarge,
                modifier = Modifier.fillMaxWidth(),
            )
            Text(
                "Lo que se habló en cada visita se anota en su historial.",
                color = P.tenue,
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(top = 4.dp),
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
