package com.zabletmist.gestortiempo.ui

import com.zabletmist.gestortiempo.dominio.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import java.time.YearMonth

@Composable
fun PestanaProgreso(vm: MainViewModel) {
    val p by vm.progreso.collectAsStateWithLifecycle()
    val actual = YearMonth.now()
    val esAnioActual = p.anio == anioDe(actual, p.iniciaEnero)
    val primerMes by vm.primerMes.collectAsStateWithLifecycle()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            Column {
                Text("Progreso", style = MaterialTheme.typography.headlineMedium)
                Text("¿Voy mejorando?", color = P.tenue, style = MaterialTheme.typography.bodyMedium)
            }
        }
        item {
            SelectorTitulo(
                texto = if (p.iniciaEnero) "Año ${p.anio}" else "Año de servicio ${p.anio}",
                puedeAvanzar = !esAnioActual,
                puedeRetroceder = p.anio > anioDe(primerMes, p.iniciaEnero),
                onAnterior = vm::anioAnterior,
                onSiguiente = vm::anioSiguiente,
            )
        }
        item { TarjetaAnio(p) }
        item { TarjetaAnalisis(p, esAnioActual, actual) }
        item { TarjetaGrafico(p, actual) }
        item {
            Text(
                "Mes por mes",
                style = MaterialTheme.typography.titleMedium,
                color = P.acento,
                modifier = Modifier.padding(top = 4.dp),
            )
        }
        val visibles = p.meses.filter { it.mes <= actual && it.mes >= primerMes }
        items(visibles, key = { it.mes.toString() }) { m ->
            val indice = p.meses.indexOf(m)
            val anterior = p.meses.getOrNull(indice - 1)
            FilaMes(m, anterior, enCurso = m.mes == actual)
        }
    }
}

@Composable
private fun TarjetaAnio(p: Progreso) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(28.dp))
            .background(DegradadoHero)
            .padding(24.dp),
    ) {
        Text(
            "TOTAL DEL AÑO",
            color = Color.White.copy(alpha = 0.75f),
            fontSize = 15.sp,
            letterSpacing = 1.5.sp,
            fontWeight = FontWeight.SemiBold,
        )
        Spacer(Modifier.height(6.dp))
        Text(formatear(p.total), color = Color.White, fontSize = 44.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(10.dp))
        Text(
            "Promedio por mes: ${formatear(p.promedioMensual)}",
            color = Color.White.copy(alpha = 0.9f),
            style = MaterialTheme.typography.bodyMedium,
        )
        Text(
            "Promedio por salida: ${formatear(p.promedioPorSalida)}",
            color = Color.White.copy(alpha = 0.9f),
            style = MaterialTheme.typography.bodyMedium,
        )
    }
}

@Composable
private fun TarjetaAnalisis(p: Progreso, esAnioActual: Boolean, actual: YearMonth) {
    val lineas = mutableListOf<Pair<String, Color?>>()

    p.comparacion?.let { c ->
        val dif = c.ahora - c.antes
        lineas += when {
            dif > 0 -> "▲ Vas mejor que el mes pasado: llevas ${formatear(c.ahora)} y a esta altura llevabas " +
                "${formatear(c.antes)} (+${formatear(dif)})." to P.bien
            dif < 0 -> "▼ Vas por debajo del mes pasado: llevas ${formatear(c.ahora)} y a esta altura llevabas " +
                "${formatear(c.antes)} (−${formatear(-dif)}). Aún hay tiempo." to P.peligro
            else -> "= Vas igual que a esta altura del mes pasado (${formatear(c.ahora)})." to null
        }
    }

    p.mejor?.let { mejor ->
        val actualTotal = p.meses.firstOrNull { it.mes == actual }?.minutos ?: 0
        if (esAnioActual && mejor.mes == actual) {
            lineas += "★ Este mes es tu mejor mes del año hasta ahora." to P.bien
        } else {
            lineas += "★ Tu mejor mes del año: ${nombreMes(mejor.mes)} con ${formatear(mejor.minutos)}." to null
            if (esAnioActual && actualTotal < mejor.minutos) {
                lineas += "Para superarlo este mes te faltan ${formatear(mejor.minutos - actualTotal + 1)}." to null
            }
        }
    }

    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = P.superficie),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Cómo vas", style = MaterialTheme.typography.titleMedium)
            if (lineas.isEmpty()) {
                Text(
                    "Cuando tengas registros de varios meses aquí verás si vas mejorando.",
                    color = P.tenue,
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
            lineas.forEach { (texto, color) ->
                Text(
                    texto,
                    style = MaterialTheme.typography.bodyLarge,
                    color = color ?: P.texto,
                    fontWeight = if (color != null) FontWeight.Medium else FontWeight.Normal,
                )
            }
        }
    }
}

@Composable
private fun TarjetaGrafico(p: Progreso, actual: YearMonth) {
    val maximo = (p.meses.maxOfOrNull { it.minutos } ?: 0).coerceAtLeast(1)
    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = P.superficie),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Text("Horas por mes", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(16.dp))
            Row(modifier = Modifier.fillMaxWidth().height(150.dp), verticalAlignment = Alignment.Bottom) {
                p.meses.forEach { m ->
                    val fraccion = (m.minutos.toFloat() / maximo).coerceIn(0f, 1f)
                    Box(modifier = Modifier.weight(1f).fillMaxHeight(), contentAlignment = Alignment.BottomCenter) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 3.dp)
                                .fillMaxHeight(fraccion.coerceAtLeast(0.02f))
                                .clip(RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp))
                                .background(
                                    when {
                                        m.mes == actual -> P.acento
                                        m.minutos == 0 -> P.superficieAlta
                                        else -> P.morado.copy(alpha = 0.7f)
                                    },
                                ),
                        )
                    }
                }
            }
            Spacer(Modifier.height(6.dp))
            Row(modifier = Modifier.fillMaxWidth()) {
                p.meses.forEach { m ->
                    Text(
                        nombreMesCorto(m.mes).take(1),
                        modifier = Modifier.weight(1f),
                        textAlign = TextAlign.Center,
                        color = if (m.mes == actual) P.acento else P.tenue,
                        fontSize = 15.sp,
                        fontWeight = if (m.mes == actual) FontWeight.Bold else FontWeight.Normal,
                    )
                }
            }
        }
    }
}

@Composable
private fun FilaMes(m: MesTotal, anterior: MesTotal?, enCurso: Boolean) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(P.superficie)
            .padding(horizontal = 18.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                nombreMes(m.mes).replaceFirstChar { it.uppercase() },
                style = MaterialTheme.typography.bodyMedium,
                color = P.tenue,
            )
            Text(formatear(m.minutos), style = MaterialTheme.typography.titleMedium)
        }
        when {
            enCurso -> Text("En curso", color = P.acento, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
            anterior != null && anterior.minutos > 0 -> {
                val dif = m.minutos - anterior.minutos
                when {
                    dif > 0 -> Text("▲ +${formatear(dif)}", color = P.bien, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                    dif < 0 -> Text("▼ −${formatear(-dif)}", color = P.peligro, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                    else -> Text("= Igual", color = P.tenue, style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
    }
}
