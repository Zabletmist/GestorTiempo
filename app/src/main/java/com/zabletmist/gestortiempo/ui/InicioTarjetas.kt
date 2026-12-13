package com.zabletmist.gestortiempo.ui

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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zabletmist.gestortiempo.data.Registro
import com.zabletmist.gestortiempo.dominio.*
import kotlinx.coroutines.delay

@Composable
internal fun TarjetaTotal(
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
internal fun BotonTarjeta(texto: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Button(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 14.dp),
        colors = ButtonDefaults.buttonColors(containerColor = Color.White.copy(alpha = 0.2f), contentColor = Color.White),
    ) { Text(texto, fontSize = 19.sp, fontWeight = FontWeight.SemiBold) }
}

@Composable
internal fun TarjetaMeta(estado: Estado, onConfigurar: () -> Unit) {
    val meta = remember(estado) { resumenMeta(estado) }
    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = P.superficie),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            if (meta == null) {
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
            } else {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Meta del mes", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                    Text("${meta.porcentaje}%", style = MaterialTheme.typography.titleMedium, color = P.acento)
                }
                Spacer(Modifier.height(12.dp))
                LinearProgressIndicator(
                    progress = { meta.avance },
                    modifier = Modifier.fillMaxWidth().height(14.dp).clip(RoundedCornerShape(50)),
                    color = P.acento,
                    trackColor = P.superficieAlta,
                    strokeCap = StrokeCap.Round,
                )
                Spacer(Modifier.height(10.dp))
                Text(
                    "${formatear(meta.totalMinutos)} de ${meta.metaHoras} h",
                    style = MaterialTheme.typography.bodyMedium,
                    color = P.tenue,
                )
                Spacer(Modifier.height(8.dp))
                Text(meta.mensaje, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
            }
        }
    }
}

@Composable
internal fun TarjetaCronometro(
    inicio: Long?,
    onIniciar: () -> Unit,
    onTerminar: (Int) -> Unit,
    onDescartar: () -> Unit,
) {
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
                RelojSalida(inicio)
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

/**
 * El único elemento que cambia cada segundo. Lee el tiempo aquí dentro para que, al avanzar el reloj,
 * solo se recomponga este texto y no toda la tarjeta (ni Inicio).
 */
@Composable
private fun RelojSalida(inicio: Long) {
    var ahora by remember(inicio) { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(inicio) {
        while (true) {
            ahora = System.currentTimeMillis()
            // Se espera hasta el próximo segundo exacto de la salida, así el reloj no se salta números.
            delay(1000L - (ahora - inicio).mod(1000L))
        }
    }
    Text(reloj(ahora - inicio), fontSize = 48.sp, fontWeight = FontWeight.Bold)
}

@Composable
internal fun TarjetaCursos(cantidad: Int, onMenos: () -> Unit, onMas: () -> Unit) {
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
internal fun FilaRegistro(registro: Registro, onEditar: () -> Unit, onBorrar: () -> Unit) {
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
