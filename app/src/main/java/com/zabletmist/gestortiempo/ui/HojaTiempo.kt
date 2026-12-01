package com.zabletmist.gestortiempo.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zabletmist.gestortiempo.dominio.*
import java.time.LocalDate

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun HojaTiempo(
    titulo: String,
    minutosIniciales: Int,
    fechaInicial: LocalDate,
    onGuardar: (Int, LocalDate) -> Unit,
    onCerrar: () -> Unit,
) {
    val maximo = Limites.MINUTOS_MAX_DIA
    var total by remember { mutableIntStateOf(minutosIniciales.coerceIn(0, maximo)) }
    var fecha by remember { mutableStateOf(fechaInicial) }
    var elegirFecha by remember { mutableStateOf(false) }
    val hoy = LocalDate.now()
    val ayer = hoy.minusDays(1)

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
            FilaAjuste("Minutos", "${total % 60}", onMenos = { cambiar(-Limites.PASO_MINUTOS) }, onMas = { cambiar(Limites.PASO_MINUTOS) })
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
