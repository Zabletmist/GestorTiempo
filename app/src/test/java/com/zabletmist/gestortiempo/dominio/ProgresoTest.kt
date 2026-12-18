package com.zabletmist.gestortiempo.dominio

import com.zabletmist.gestortiempo.data.Registro
import java.time.LocalDate
import java.time.YearMonth
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class ProgresoTest {
    private fun reg(f: LocalDate, min: Int) = Registro(fecha = f.toEpochDay(), minutos = min)

    @Test fun septiembreEmpiezaElAnioSiguiente() {
        assertEquals(2026, anioServicio(YearMonth.of(2025, 9)))
        assertEquals(2026, anioServicio(YearMonth.of(2026, 8)))
        assertEquals(2027, anioServicio(YearMonth.of(2026, 9)))
    }

    @Test fun elAnioTieneDoceMesesDeSeptiembreAAgosto() {
        val p = calcularProgreso(2026, emptyList(), emptyList(), LocalDate.of(2026, 3, 10))
        assertEquals(12, p.meses.size)
        assertEquals(YearMonth.of(2025, 9), p.meses.first().mes)
        assertEquals(YearMonth.of(2026, 8), p.meses.last().mes)
    }

    @Test fun sumaTotalesYSalidasPorMes() {
        val regs = listOf(
            reg(LocalDate.of(2025, 9, 3), 60),
            reg(LocalDate.of(2025, 9, 3), 30), // mismo día: una sola salida
            reg(LocalDate.of(2025, 10, 5), 120),
        )
        val p = calcularProgreso(2026, regs, emptyList(), LocalDate.of(2026, 3, 10))
        assertEquals(90, p.meses[0].minutos)
        assertEquals(1, p.meses[0].salidas)
        assertEquals(120, p.meses[1].minutos)
        assertEquals(210, p.total)
        assertEquals(p.meses[1], p.mejor)
        assertEquals(105, p.promedioMensual) // (90 + 120) / 2 meses con actividad
        assertEquals(105, p.promedioPorSalida) // 210 / 2 salidas
    }

    @Test fun sinDatosTodoEsCero() {
        val p = Progreso(anio = 2026)
        assertEquals(0, p.total)
        assertNull(p.mejor)
        assertEquals(0, p.promedioMensual)
        assertEquals(0, p.promedioPorSalida)
    }

    @Test fun comparaConElMesPasadoALaMismaAltura() {
        val hoy = LocalDate.of(2026, 3, 10)
        val marzo = listOf(reg(LocalDate.of(2026, 3, 2), 100))
        val febrero = listOf(
            reg(LocalDate.of(2026, 2, 5), 60), // cuenta (día 5 <= 10)
            reg(LocalDate.of(2026, 2, 20), 500), // no cuenta
        )
        val p = calcularProgreso(2026, marzo, febrero, hoy)
        assertNotNull(p.comparacion)
        assertEquals(100, p.comparacion!!.ahora)
        assertEquals(60, p.comparacion!!.antes)
    }

    @Test fun noComparaEnUnAnioQueNoEsElActual() {
        val p = calcularProgreso(
            2025, emptyList(), listOf(reg(LocalDate.of(2026, 2, 5), 60)), LocalDate.of(2026, 3, 10),
        )
        assertNull(p.comparacion)
    }

    @Test fun noComparaSiElMesPasadoEstaVacio() {
        val p = calcularProgreso(2026, emptyList(), emptyList(), LocalDate.of(2026, 3, 10))
        assertNull(p.comparacion)
    }

    @Test fun anioCalendarioVaDeEneroADiciembre() {
        val p = calcularProgreso(2026, emptyList(), emptyList(), LocalDate.of(2026, 3, 10), iniciaEnero = true)
        assertEquals(YearMonth.of(2026, 1), p.meses.first().mes)
        assertEquals(YearMonth.of(2026, 12), p.meses.last().mes)
        assertEquals(2026, anioDe(YearMonth.of(2026, 9), true))
        assertEquals(2027, anioDe(YearMonth.of(2026, 9), false))
        assertEquals(YearMonth.of(2025, 9), inicioAnio(2026, false))
    }
}
