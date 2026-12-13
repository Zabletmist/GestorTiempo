package com.zabletmist.gestortiempo.dominio

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class VisitasTest {
    private val hoy = 100L

    @Test fun laPrimeraVisitaFijaUltima() {
        assertEquals(Seguimiento(ultima = hoy, proxima = null), seguimientoTrasVisita(null, null, hoy))
    }

    @Test fun ultimaAvanzaConUnaVisitaMasReciente() {
        assertEquals(hoy, seguimientoTrasVisita(90L, null, hoy).ultima)
    }

    @Test fun unaVisitaAntiguaNoRetrasaUltima() {
        assertEquals(hoy, seguimientoTrasVisita(hoy, null, 80L).ultima)
    }

    @Test fun limpiaProximaSiEsAnteriorALaVisita() {
        assertNull(seguimientoTrasVisita(null, 95L, hoy).proxima)
    }

    @Test fun limpiaProximaSiEsLaMismaFecha() {
        assertNull(seguimientoTrasVisita(null, hoy, hoy).proxima)
    }

    @Test fun noEliminaUnaProximaFutura() {
        assertEquals(105L, seguimientoTrasVisita(null, 105L, hoy).proxima)
    }

    @Test fun unaVisitaAnteriorALaProximaLaConserva() {
        // Anotar con retraso una visita de hace una semana no borra la cita de hoy.
        assertEquals(hoy, seguimientoTrasVisita(null, hoy, hoy - 7).proxima)
    }

    @Test fun sinProximaSigueSinProxima() {
        assertNull(seguimientoTrasVisita(90L, null, hoy).proxima)
    }
}
