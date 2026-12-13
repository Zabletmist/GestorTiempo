package com.zabletmist.gestortiempo.data

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Respaldo versión 2 (con historial de visitas) y compatibilidad con la versión 1. */
class RespaldoV2Test {
    private val dia = LocalDate.of(2026, 11, 10).toEpochDay()

    private val ana = Revisita(
        id = 5, nombre = "Ana", direccion = "Calle 1", nota = "Nota general de Ana",
        proxima = dia + 7, ultima = dia - 1, estudio = true,
    )
    private val luis = Revisita(id = 9, nombre = "Luis", ultima = dia)
    private val visitas = listOf(
        Visita(id = 1, revisitaId = 5, fecha = dia - 1, nota = "Habló de; su familia\ny pidió volver"),
        Visita(id = 2, revisitaId = 9, fecha = dia, nota = ""),
        Visita(id = 3, revisitaId = 5, fecha = dia - 30, nota = "Primera visita"),
    )

    private fun respaldoCompleto() = Respaldo.generar(
        registros = listOf(Registro(fecha = dia, minutos = 90)),
        cursos = listOf(Cursos("2026-11", 2)),
        revisitas = listOf(ana, luis),
        ajustes = mapOf("meta" to "40", "nombre" to "José María"),
        visitas = visitas,
    )

    // ---- Exportación e importación versión 2 ----

    @Test fun elRespaldoNuevoEsVersion2() {
        assertTrue(respaldoCompleto().startsWith("GESTOR-TIEMPO 2\n"))
    }

    @Test fun v2IdaYVueltaConservaTodo() {
        val d = Respaldo.leer(respaldoCompleto())!!
        assertEquals(2, d.version)
        assertEquals(0, d.invalidas)
        assertEquals(listOf(Registro(fecha = dia, minutos = 90)), d.registros)
        assertEquals(listOf(Cursos("2026-11", 2)), d.cursos)
        assertEquals(listOf(ana, luis), d.revisitas)
        assertEquals("José María", d.ajustes["nombre"])
        assertEquals("40", d.ajustes["meta"])
        assertEquals(
            visitas.map { Triple(it.revisitaId, it.fecha, it.nota) },
            d.visitas.map { Triple(it.revisitaId, it.fecha, it.nota) },
        )
    }

    @Test fun v2CuentaTodoEnElTotal() {
        val d = Respaldo.leer(respaldoCompleto())!!
        assertEquals(1 + 1 + 2 + 3, d.total)
    }

    @Test fun leerYVolverAEscribirDaElMismoTexto() {
        val texto = respaldoCompleto()
        val d = Respaldo.leer(texto)!!
        assertEquals(
            texto,
            Respaldo.generar(d.registros, d.cursos, d.revisitas, d.ajustes, d.visitas),
        )
    }

    // ---- Conservación de relaciones ----

    @Test fun cadaVisitaSigueApuntandoASuContacto() {
        val d = Respaldo.leer(respaldoCompleto())!!
        val porId = d.revisitas.associateBy { it.id }
        assertTrue(d.relacionesCoherentes())
        assertEquals("Ana", porId.getValue(d.visitas[0].revisitaId).nombre)
        assertEquals("Luis", porId.getValue(d.visitas[1].revisitaId).nombre)
        assertEquals("Ana", porId.getValue(d.visitas[2].revisitaId).nombre)
        assertEquals(2, d.visitas.count { it.revisitaId == 5L })
    }

    @Test fun elOrdenDeLasLineasNoRompeElEnlace() {
        val d = Respaldo.leer(
            """
            GESTOR-TIEMPO 2
            H;40;$dia;visita antes que el contacto
            V;40;Marta;;;-;$dia;0
            """.trimIndent(),
        )!!
        assertEquals(0, d.invalidas)
        assertEquals(1, d.visitas.size)
        assertEquals(40L, d.visitas.single().revisitaId)
        assertTrue(d.relacionesCoherentes())
    }

    @Test fun v2NoDuplicaLaUltimaVisitaComoEntradaDeHistorial() {
        // En v2 el historial ya trae todo: «ultima» no se convierte en una visita más.
        val d = Respaldo.leer("GESTOR-TIEMPO 2\nV;1;Ana;;;-;$dia;0")!!
        assertEquals(0, d.visitas.size)
        assertEquals(dia, d.revisitas.single().ultima)
    }

    // ---- Compatibilidad con la versión 1 ----

    @Test fun v1SeSigueLeyendo() {
        val d = Respaldo.leer(
            """
            GESTOR-TIEMPO 1
            R;$dia;60
            C;2026-11;3
            V;Ana;Calle 1;nota;${dia + 3};${dia - 2};1
            V;Luis;;;-;-;0
            V;Marta;;;-;$dia;0
            A;meta;30
            """.trimIndent(),
        )!!
        assertEquals(1, d.version)
        assertEquals(0, d.invalidas)
        assertEquals(1, d.registros.size)
        assertEquals(listOf("Ana", "Luis", "Marta"), d.revisitas.map { it.nombre })
        assertEquals("30", d.ajustes["meta"])
    }

    @Test fun v1ConvierteCadaUltimaEnUnaVisitaSinNota() {
        val d = Respaldo.leer(
            """
            GESTOR-TIEMPO 1
            V;Ana;;;${dia + 3};${dia - 2};1
            V;Luis;;;-;-;0
            V;Marta;;;-;$dia;0
            """.trimIndent(),
        )!!
        val porId = d.revisitas.associateBy { it.id }
        assertEquals(2, d.visitas.size) // Luis no tenía «ultima»
        assertEquals(listOf("Ana", "Marta"), d.visitas.map { porId.getValue(it.revisitaId).nombre })
        assertEquals(listOf(dia - 2, dia), d.visitas.map { it.fecha })
        assertTrue(d.visitas.all { it.nota.isEmpty() })
        assertTrue(d.relacionesCoherentes())
    }

    @Test fun v1ConservaUltimaYProximaEnLaRevisita() {
        val d = Respaldo.leer("GESTOR-TIEMPO 1\nV;Ana;;;${dia + 3};${dia - 2};0")!!
        assertEquals(dia + 3, d.revisitas.single().proxima)
        assertEquals(dia - 2, d.revisitas.single().ultima)
    }

    @Test fun v1NoTieneLineasDeVisita() {
        val d = Respaldo.leer("GESTOR-TIEMPO 1\nV;Ana;;;-;-;0\nH;1;$dia;x")!!
        assertEquals(0, d.visitas.size)
        assertEquals(1, d.invalidas)
    }

    @Test fun cabeceraSinNumeroCuentaComoV1() {
        val d = Respaldo.leer("GESTOR-TIEMPO\nV;Ana;;;-;${dia};0")!!
        assertEquals(1, d.version)
        assertEquals(1, d.visitas.size)
    }

    // ---- Archivos inválidos ----

    @Test fun versionDesconocidaSeRechaza() {
        assertNull(Respaldo.leer("GESTOR-TIEMPO 3\nR;$dia;60"))
        assertNull(Respaldo.leer("GESTOR-TIEMPO 0\nR;$dia;60"))
        assertNull(Respaldo.leer("GESTOR-TIEMPO 2x\nR;$dia;60"))
        assertNull(Respaldo.leer("GESTOR-TIEMPO dos\nR;$dia;60"))
    }

    @Test fun archivosQueNoSonRespaldoSeRechazan() {
        assertNull(Respaldo.leer(""))
        assertNull(Respaldo.leer("   \n\n  "))
        assertNull(Respaldo.leer("{\"registros\": []}"))
        assertNull(Respaldo.leer("R;$dia;60\nGESTOR-TIEMPO 2"))
    }

    @Test fun soloCabeceraV2NoTraeDatos() {
        val d = Respaldo.leer("GESTOR-TIEMPO 2\n")
        assertNotNull(d)
        assertEquals(0, d!!.total)
    }

    @Test fun visitaDeUnContactoQueNoExisteSeDescarta() {
        val d = Respaldo.leer("GESTOR-TIEMPO 2\nV;1;Ana;;;-;-;0\nH;99;$dia;huérfana\nH;1;$dia;buena")!!
        assertEquals(1, d.visitas.size)
        assertEquals("buena", d.visitas.single().nota)
        assertEquals(1, d.invalidas)
        assertTrue(d.relacionesCoherentes())
    }

    @Test fun siElContactoEstaDanadoSusVisitasTambienSeDescartan() {
        val d = Respaldo.leer("GESTOR-TIEMPO 2\nV;1;;;;-;-;0\nH;1;$dia;x")!!
        assertEquals(0, d.total)
        assertEquals(2, d.invalidas)
    }

    @Test fun identificadoresRepetidosONoValidosSeDescartan() {
        val d = Respaldo.leer(
            """
            GESTOR-TIEMPO 2
            V;1;Ana;;;-;-;0
            V;1;Intrusa;;;-;-;0
            V;-3;Negativo;;;-;-;0
            V;abc;Letras;;;-;-;0
            V;;Vacio;;;-;-;0
            """.trimIndent(),
        )!!
        assertEquals(listOf("Ana"), d.revisitas.map { it.nombre })
        assertEquals(4, d.invalidas)
    }

    @Test fun lineasDeVisitaDanadasSeDescartan() {
        val d = Respaldo.leer(
            """
            GESTOR-TIEMPO 2
            V;1;Ana;;;-;-;0
            H;1;abc;x
            H;1;1;x
            H;abc;$dia;x
            H;1;$dia
            H;1;$dia;%ZZ
            H;1;$dia;ok
            """.trimIndent(),
        )!!
        assertEquals(listOf("ok"), d.visitas.map { it.nota })
        assertEquals(5, d.invalidas)
    }

    @Test fun recortaLaNotaDeUnaVisitaLarga() {
        val larga = "n".repeat(2000)
        val d = Respaldo.leer("GESTOR-TIEMPO 2\nV;1;Ana;;;-;-;0\nH;1;$dia;$larga")!!
        assertEquals(400, d.visitas.single().nota.length)
    }

    @Test fun relacionesIncoherentesSeDetectan() {
        val huerfana = Respaldo.Datos(
            registros = emptyList(), cursos = emptyList(), revisitas = listOf(ana),
            visitas = listOf(Visita(revisitaId = 77, fecha = dia)), ajustes = emptyMap(),
        )
        assertFalse(huerfana.relacionesCoherentes())
        val repetidos = Respaldo.Datos(
            registros = emptyList(), cursos = emptyList(), revisitas = listOf(ana, ana.copy(nombre = "Otra")),
            visitas = emptyList(), ajustes = emptyMap(),
        )
        assertFalse(repetidos.relacionesCoherentes())
    }

    @Test fun cualquierArchivoLeidoQuedaCoherente() {
        // Mezcla de líneas buenas, rotas y desordenadas: lo que salga de leer() siempre se puede importar.
        val d = Respaldo.leer(
            """
            GESTOR-TIEMPO 2
            H;2;$dia;a
            V;2;B;;;-;-;0
            H;1;$dia;b
            V;1;;;;-;-;0
            H;3;$dia;c
            R;1;1
            ???
            """.trimIndent(),
        )!!
        assertTrue(d.relacionesCoherentes())
        assertEquals(listOf(2L), d.revisitas.map { it.id })
        assertEquals(listOf("a"), d.visitas.map { it.nota })
    }
}
