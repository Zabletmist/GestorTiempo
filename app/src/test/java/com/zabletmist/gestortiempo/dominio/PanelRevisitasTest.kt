package com.zabletmist.gestortiempo.dominio

import com.zabletmist.gestortiempo.data.Revisita
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class PanelRevisitasTest {
    private val hoy = 100L

    private val ana = Revisita(id = 1, nombre = "Ana María", direccion = "Calle Sol 4", nota = "Le interesó la creación", proxima = 90, estudio = true)
    private val luis = Revisita(id = 2, nombre = "Luis", direccion = "Av. Luna 10", proxima = 100)
    private val marta = Revisita(id = 3, nombre = "Marta", proxima = 105, estudio = true)
    private val pedro = Revisita(id = 4, nombre = "Pedro", nota = "Pidió volver el sábado")
    private val sofia = Revisita(id = 5, nombre = "José", direccion = "Calle Mar 2", proxima = 95)
    private val lista = listOf(ana, luis, marta, pedro, sofia)

    private fun ids(filtro: FiltroRevisitas, consulta: String = "") =
        filtrarRevisitas(lista, filtro, consulta, hoy).map { it.id }

    @Test fun resumenCuentaAtrasadasHoyYProximas() {
        assertEquals(ResumenPanel(atrasadas = 2, hoy = 1, proximas = 1), resumenPanel(lista, hoy))
    }

    @Test fun resumenDeListaVacia() {
        assertEquals(ResumenPanel(0, 0, 0), resumenPanel(emptyList(), hoy))
    }

    @Test fun filtroTodasDevuelveLaMismaLista() {
        assertSame(lista, filtrarRevisitas(lista, FiltroRevisitas.TODAS, "", hoy))
    }

    @Test fun pendientesSonHoyYAtrasadas() = assertEquals(listOf(1L, 2L, 5L), ids(FiltroRevisitas.PENDIENTES))
    @Test fun atrasadasSonLasAnterioresAHoy() = assertEquals(listOf(1L, 5L), ids(FiltroRevisitas.ATRASADAS))
    @Test fun hoySoloLasDeHoy() = assertEquals(listOf(2L), ids(FiltroRevisitas.HOY))
    @Test fun estudiosSoloLosEstudios() = assertEquals(listOf(1L, 3L), ids(FiltroRevisitas.ESTUDIOS))
    @Test fun sinFechaSoloLasQueNoTienenProxima() = assertEquals(listOf(4L), ids(FiltroRevisitas.SIN_FECHA))

    @Test fun pendientesCoincideConLaInsignia() {
        // La insignia cuenta «proxima <= hoy»; el filtro Pendientes debe mostrar exactamente esas.
        assertEquals(lista.count { it.proxima != null && it.proxima <= hoy }, ids(FiltroRevisitas.PENDIENTES).size)
    }

    @Test fun buscaPorNombre() = assertEquals(listOf(2L), ids(FiltroRevisitas.TODAS, "luis"))
    @Test fun buscaPorDireccion() = assertEquals(listOf(1L, 5L), ids(FiltroRevisitas.TODAS, "calle"))
    @Test fun buscaEnLaNotaGeneral() = assertEquals(listOf(4L), ids(FiltroRevisitas.TODAS, "sábado"))

    @Test fun ignoraMayusculasYAcentos() {
        assertEquals(listOf(1L), ids(FiltroRevisitas.TODAS, "MARIA"))
        assertEquals(listOf(5L), ids(FiltroRevisitas.TODAS, "jose"))
        assertEquals(listOf(4L), ids(FiltroRevisitas.TODAS, "sabado"))
        assertEquals(listOf(1L), ids(FiltroRevisitas.TODAS, "creacion"))
    }

    @Test fun todasLasPalabrasDebenAparecer() {
        assertEquals(listOf(1L), ids(FiltroRevisitas.TODAS, "ana sol"))
        assertTrue(ids(FiltroRevisitas.TODAS, "ana luna").isEmpty())
    }

    @Test fun elFiltroYLaBusquedaSeCombinan() {
        assertEquals(listOf(1L), ids(FiltroRevisitas.ATRASADAS, "ana"))
        assertEquals(listOf(5L), ids(FiltroRevisitas.ATRASADAS, "mar 2"))
        assertTrue(ids(FiltroRevisitas.HOY, "ana").isEmpty())
    }

    @Test fun espaciosSobrantesNoCambianNada() {
        assertEquals(listOf(2L), ids(FiltroRevisitas.TODAS, "  luis  "))
        assertSame(lista, filtrarRevisitas(lista, FiltroRevisitas.TODAS, "   ", hoy))
    }

    @Test fun sinCoincidenciasDevuelveListaVacia() {
        assertTrue(ids(FiltroRevisitas.TODAS, "zzz").isEmpty())
    }

    @Test fun conservaElOrdenOriginal() {
        assertEquals(listOf(1L, 5L), ids(FiltroRevisitas.TODAS, "calle"))
    }
}
