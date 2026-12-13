package com.zabletmist.gestortiempo.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class PapeleraRevisitasTest {
    private val ana = Revisita(id = 1, nombre = "Ana")
    private val luis = Revisita(id = 2, nombre = "Luis")
    private val visitasAna = listOf(Visita(id = 10, revisitaId = 1, fecha = 5, nota = "a"), Visita(id = 11, revisitaId = 1, fecha = 6))

    @Test fun guardaLaRevisitaConTodoSuHistorial() {
        val p = PapeleraRevisitas()
        p.guardar(ana, visitasAna)
        val e = p.obtener(1)!!
        assertEquals(ana, e.revisita)
        assertEquals(visitasAna, e.visitas)
    }

    @Test fun descartarLimpiaLosDatosTemporales() {
        val p = PapeleraRevisitas()
        p.guardar(ana, visitasAna)
        p.descartar(1)
        assertNull(p.obtener(1))
        assertEquals(0, p.cantidad)
    }

    @Test fun borrarOtraRevisitaNoPisaLaPrimera() {
        val p = PapeleraRevisitas()
        p.guardar(ana, visitasAna)
        p.guardar(luis, emptyList())
        assertEquals(2, p.cantidad)
        p.descartar(2)
        assertNotNull(p.obtener(1))
        assertEquals(visitasAna, p.obtener(1)!!.visitas)
    }

    @Test fun pedirUnaQueNoEstaDevuelveNulo() {
        assertNull(PapeleraRevisitas().obtener(99))
    }

    @Test fun descartarDosVecesNoFalla() {
        val p = PapeleraRevisitas()
        p.guardar(ana, emptyList())
        p.descartar(1)
        p.descartar(1)
        assertEquals(0, p.cantidad)
    }

    @Test fun limpiarVaciaTodo() {
        val p = PapeleraRevisitas()
        p.guardar(ana, visitasAna)
        p.guardar(luis, emptyList())
        p.limpiar()
        assertEquals(0, p.cantidad)
    }
}
