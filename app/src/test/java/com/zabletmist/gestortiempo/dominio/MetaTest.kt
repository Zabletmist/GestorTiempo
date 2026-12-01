package com.zabletmist.gestortiempo.dominio

import com.zabletmist.gestortiempo.data.Registro
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MetaTest {
    // Noviembre de 2026 empieza en domingo y termina en lunes (30).
    private val hoy = LocalDate.of(2026, 11, 10) // martes
    private val mes = YearMonth.of(2026, 11)

    private fun estado(
        meta: Int = 10,
        dias: Set<Int> = emptySet(),
        minutos: Int = 0,
        mes: YearMonth = YearMonth.now(),
        registros: List<Registro> = if (minutos > 0) listOf(Registro(fecha = 1, minutos = minutos)) else emptyList(),
    ) = Estado(mes = mes, registros = registros, ajustes = Ajustes(metaHoras = meta, dias = dias))

    @Test fun porcentajeSinMetaEsCero() = assertEquals(0, porcentajeMeta(300, 0))
    @Test fun porcentajeNormal() = assertEquals(50, porcentajeMeta(300, 10))
    @Test fun porcentajeTieneTope() = assertEquals(999, porcentajeMeta(1_000_000, 1))

    @Test fun cuentaLosDiasElegidosHastaFinDeMes() {
        val martes = DayOfWeek.TUESDAY.value
        // Martes 10, 17, 24 de noviembre de 2026.
        assertEquals(3, salidasRestantes(estado(dias = setOf(martes), mes = mes), hoy))
    }

    @Test fun hoyNoCuentaSiYaHayRegistroDeHoy() {
        val martes = DayOfWeek.TUESDAY.value
        val e = estado(dias = setOf(martes), mes = mes, registros = listOf(Registro(fecha = hoy.toEpochDay(), minutos = 60)))
        assertEquals(2, salidasRestantes(e, hoy))
    }

    @Test fun sinMetaNoHayResumen() = assertNull(resumenMeta(estado(meta = 0), hoy))

    @Test fun metaCumplida() {
        val r = resumenMeta(estado(meta = 1, minutos = 60), hoy)!!
        assertEquals("¡Meta cumplida!", r.mensaje)
        assertEquals(1f, r.avance, 0f)
        assertEquals(100, r.porcentaje)
    }

    @Test fun sinDiasPideElegirlos() {
        val r = resumenMeta(estado(meta = 10, minutos = 60, mes = YearMonth.now()), hoy)!!
        assertTrue(r.mensaje.contains("Elige los días"))
    }

    @Test fun repartePorSalidaRedondeandoHaciaArriba() {
        // Todos los días son de salida; desde el día 1 quedan tantas salidas como días tiene el mes.
        val primero = YearMonth.now().atDay(1)
        val e = estado(meta = 10, dias = (1..7).toSet())
        val n = YearMonth.now().lengthOfMonth()
        val esperado = formatear((600 + n - 1) / n)
        val r = resumenMeta(e, primero)!!
        assertEquals("Faltan 10 h. Te quedan $n salidas: unos $esperado en cada una.", r.mensaje)
    }

    @Test fun enUnMesPasadoSoloDiceCuantoFaltoYNoDaRitmo() {
        val pasado = YearMonth.now().minusMonths(2)
        val r = resumenMeta(estado(meta = 10, minutos = 60, mes = pasado), hoy)!!
        assertEquals("Faltaron 9 h.", r.mensaje)
    }
}
