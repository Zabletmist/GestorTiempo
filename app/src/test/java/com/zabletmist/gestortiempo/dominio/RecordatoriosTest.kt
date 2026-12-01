package com.zabletmist.gestortiempo.dominio

import java.time.ZoneId
import java.time.ZonedDateTime
import org.junit.Assert.assertEquals
import org.junit.Test

class RecordatoriosTest {
    private val zona = ZoneId.of("America/Havana")

    @Test fun antesDelUltimoDiaEsEsteMes() {
        val r = proximoRecordatorio(ZonedDateTime.of(2026, 11, 10, 9, 0, 0, 0, zona))
        assertEquals(30, r.dayOfMonth)
        assertEquals(11, r.monthValue)
        assertEquals(20, r.hour)
    }

    @Test fun despuesDeLasOchoPasaAlMesSiguiente() {
        val r = proximoRecordatorio(ZonedDateTime.of(2026, 11, 30, 21, 0, 0, 0, zona))
        assertEquals(12, r.monthValue)
        assertEquals(31, r.dayOfMonth)
    }

    @Test fun cambiaDeAnioEnDiciembre() {
        val r = proximoRecordatorio(ZonedDateTime.of(2026, 12, 31, 22, 0, 0, 0, zona))
        assertEquals(2027, r.year)
        assertEquals(1, r.monthValue)
        assertEquals(31, r.dayOfMonth)
    }

    @Test fun febreroBisiesto() {
        val r = proximoRecordatorio(ZonedDateTime.of(2028, 2, 1, 8, 0, 0, 0, zona))
        assertEquals(29, r.dayOfMonth)
    }

    @Test fun siFaltaMenosDeUnMinutoVaAlSiguiente() {
        val r = proximoRecordatorio(ZonedDateTime.of(2026, 11, 30, 19, 59, 30, 0, zona))
        assertEquals(12, r.monthValue)
    }
}
