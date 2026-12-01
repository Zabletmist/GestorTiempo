package com.zabletmist.gestortiempo.dominio

import org.junit.Assert.assertEquals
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
}
