package com.zabletmist.gestortiempo.dominio

import java.time.LocalDate
import java.time.YearMonth
import java.time.format.TextStyle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FormatoTest {
    @Test fun formateaMinutosSueltos() = assertEquals("45 min", formatear(45))
    @Test fun formateaHorasExactas() = assertEquals("2 h", formatear(120))
    @Test fun formateaHorasYMinutos() = assertEquals("1 h 30 min", formatear(90))
    @Test fun formateaCero() = assertEquals("0 min", formatear(0))

    @Test fun relojConHorasMinutosYSegundos() = assertEquals("1:02:03", reloj(3_723_000))
    @Test fun relojNoMuestraNegativos() = assertEquals("0:00:00", reloj(-5_000))

    @Test fun minutosDesdeRedondeaAlMasCercano() {
        assertEquals(2, minutosDesde(inicio = 0, ahora = 90_000)) // 1,5 min -> 2
        assertEquals(1, minutosDesde(inicio = 0, ahora = 80_000)) // 1,33 min -> 1
    }

    @Test fun minutosDesdeNuncaBajaDeUno() = assertEquals(1, minutosDesde(inicio = 1_000, ahora = 1_000))

    @Test fun minutosDesdeTopeDeUnDia() =
        assertEquals(Limites.MINUTOS_MAX_DIA, minutosDesde(inicio = 0, ahora = 48L * 3_600_000))

    // Los nombres de días y meses ahora se guardan en memoria; tienen que seguir siendo los mismos de siempre.
    @Test fun fechaCortaNoCambioConLaCache() {
        val primero = LocalDate.of(2026, 1, 1)
        for (d in 0L..800L) {
            val f = primero.plusDays(d)
            val dia = f.dayOfWeek.getDisplayName(TextStyle.SHORT, ES).replaceFirstChar { it.uppercase() }
            val mes = f.month.getDisplayName(TextStyle.SHORT, ES)
            assertEquals("$dia ${f.dayOfMonth} $mes", fechaCorta(f))
            assertEquals(fechaCorta(f), fechaCorta(f.toEpochDay()))
        }
    }

    @Test fun nombreMesNoCambioConLaCache() {
        for (m in 1..12) {
            val ym = YearMonth.of(2026, m)
            assertEquals(ym.month.getDisplayName(TextStyle.FULL, ES) + " de 2026", nombreMes(ym))
            assertEquals(
                ym.month.getDisplayName(TextStyle.SHORT, ES).replaceFirstChar { it.uppercase() },
                nombreMesCorto(ym),
            )
        }
    }

    @Test fun fechaConAnioAgregaElAnio() {
        val f = LocalDate.of(2025, 12, 31)
        assertEquals("${fechaCorta(f)} 2025", fechaConAnio(f.toEpochDay()))
        assertTrue(fechaConAnio(LocalDate.of(2026, 11, 10).toEpochDay()).endsWith(" 2026"))
    }
}
