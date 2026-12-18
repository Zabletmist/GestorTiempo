package com.zabletmist.gestortiempo.dominio

import org.junit.Assert.assertEquals
import org.junit.Test

class AjustesMapaTest {
    @Test fun idaYVueltaConservaLosAjustes() {
        val a = Ajustes("Ana", 50, setOf(2, 4, 6), true, 2, 1, anioEnero = true)
        assertEquals(a, Ajustes().conMapa(a.aMapa()))
    }

    @Test fun lasClavesQueFaltanDejanElValorActual() {
        val a = Ajustes(nombre = "Luis", metaHoras = 30)
        assertEquals(a, a.conMapa(emptyMap()))
    }

    @Test fun losValoresFueraDeRangoSeLimitan() {
        val r = Ajustes().conMapa(mapOf("meta" to "99999", "tamano" to "9", "dias" to "0,3,8"))
        assertEquals(Limites.META_MAX_HORAS, r.metaHoras)
        assertEquals(Limites.NIVELES_TAMANO - 1, r.tamano)
        assertEquals(setOf(3), r.dias)
    }
}
