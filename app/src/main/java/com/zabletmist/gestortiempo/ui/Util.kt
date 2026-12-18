package com.zabletmist.gestortiempo.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowLeft
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDefaults
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

// ---------- Componentes compartidos ----------

@Composable
internal fun BotonRedondo(texto: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(52.dp)
            .clip(CircleShape)
            .background(P.superficieAlta)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(texto, fontSize = 28.sp, color = P.acento, fontWeight = FontWeight.Bold)
    }
}

@Composable
internal fun FilaAjuste(etiqueta: String, valor: String, onMenos: () -> Unit, onMas: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(P.superficieAlta)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(etiqueta, modifier = Modifier.weight(1f), color = P.tenue, style = MaterialTheme.typography.bodyLarge)
        BotonRedondo("−", onMenos)
        Text(valor, fontSize = 30.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, modifier = Modifier.width(64.dp))
        BotonRedondo("+", onMas)
    }
}

@Composable
internal fun ChipAccion(texto: String, onClick: () -> Unit) {
    AssistChip(
        onClick = onClick,
        label = { Text(texto, fontSize = 18.sp) },
        shape = RoundedCornerShape(50),
        colors = AssistChipDefaults.assistChipColors(containerColor = P.superficieAlta, labelColor = P.acento),
        border = null,
    )
}

@Composable
internal fun ChipOpcion(texto: String, seleccionado: Boolean, onClick: () -> Unit) {
    FilterChip(
        selected = seleccionado,
        onClick = onClick,
        label = { Text(texto, fontSize = 18.sp) },
        shape = RoundedCornerShape(50),
        colors = FilterChipDefaults.filterChipColors(
            containerColor = P.superficieAlta,
            labelColor = P.tenue,
            selectedContainerColor = P.morado,
            selectedLabelColor = Color.White,
        ),
        border = null,
        modifier = Modifier.padding(vertical = 2.dp),
    )
}

@Composable
internal fun Etiqueta(texto: String) {
    Text(
        texto,
        style = MaterialTheme.typography.titleMedium,
        color = P.acento,
        modifier = Modifier.padding(bottom = 10.dp),
    )
}

@Composable
internal fun SelectorTitulo(
    texto: String,
    puedeAvanzar: Boolean,
    puedeRetroceder: Boolean = true,
    onAnterior: () -> Unit,
    onSiguiente: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        IconButton(
            onClick = onAnterior,
            enabled = puedeRetroceder,
            modifier = Modifier.size(52.dp),
            colors = IconButtonDefaults.iconButtonColors(
                containerColor = P.superficie,
                contentColor = P.texto,
                disabledContainerColor = P.superficie,
                disabledContentColor = P.tenue.copy(alpha = 0.4f),
            ),
        ) { Icon(Icons.Default.KeyboardArrowLeft, contentDescription = "Anterior", modifier = Modifier.size(30.dp)) }
        Text(
            texto,
            style = MaterialTheme.typography.titleMedium,
            textAlign = TextAlign.Center,
            modifier = Modifier.weight(1f),
        )
        IconButton(
            onClick = onSiguiente,
            enabled = puedeAvanzar,
            modifier = Modifier.size(52.dp),
            colors = IconButtonDefaults.iconButtonColors(
                containerColor = P.superficie,
                contentColor = P.texto,
                disabledContainerColor = P.superficie,
                disabledContentColor = P.tenue.copy(alpha = 0.4f),
            ),
        ) { Icon(Icons.Default.KeyboardArrowRight, contentDescription = "Siguiente", modifier = Modifier.size(30.dp)) }
    }
}

/** Selector de fecha. [permitir] decide qué días se pueden elegir. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun DialogoFecha(
    inicial: LocalDate,
    permitir: (LocalDate) -> Boolean,
    onElegir: (LocalDate) -> Unit,
    onCerrar: () -> Unit,
) {
    fun aFecha(ms: Long) = Instant.ofEpochMilli(ms).atZone(ZoneOffset.UTC).toLocalDate()

    val estado = rememberDatePickerState(
        initialSelectedDateMillis = inicial.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli(),
        selectableDates = object : SelectableDates {
            override fun isSelectableDate(utcTimeMillis: Long): Boolean = permitir(aFecha(utcTimeMillis))
        },
    )
    DatePickerDialog(
        onDismissRequest = onCerrar,
        confirmButton = {
            TextButton(onClick = {
                estado.selectedDateMillis?.let { onElegir(aFecha(it)) }
                onCerrar()
            }) { Text("Aceptar", color = P.acento, fontSize = 18.sp) }
        },
        dismissButton = {
            TextButton(onClick = onCerrar) { Text("Cancelar", color = P.tenue, fontSize = 18.sp) }
        },
        colors = DatePickerDefaults.colors(containerColor = P.superficie),
    ) {
        DatePicker(state = estado)
    }
}
