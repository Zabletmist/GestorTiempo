package com.zabletmist.gestortiempo.data

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class RespaldoTest {
    private val dia = LocalDate.of(2026, 11, 10).toEpochDay()

    @Test fun idaYVueltaConservaTodo() {
        val texto = Respaldo.generar(
            registros = listOf(Registro(fecha = dia, minutos = 90)),
            cursos = listOf(Cursos("2026-11", 2)),
            revisitas = listOf(Revisita(nombre = "Ana; Pérez", direccion = "Calle 1", nota = "Línea\nnueva", proxima = dia, ultima = null, estudio = true)),
            ajustes = mapOf("meta" to "40", "nombre" to "José María"),
        )
        val d = Respaldo.leer(texto)!!
        assertEquals(0, d.invalidas)
        assertEquals(listOf(Registro(fecha = dia, minutos = 90)), d.registros)
        assertEquals(listOf(Cursos("2026-11", 2)), d.cursos)
        assertEquals("Ana; Pérez", d.revisitas.single().nombre)
        assertEquals("Línea\nnueva", d.revisitas.single().nota)
        assertEquals(true, d.revisitas.single().estudio)
        assertEquals("José María", d.ajustes["nombre"])
        assertEquals("40", d.ajustes["meta"])
    }

    @Test fun textoAjenoSeRechaza() {
        assertNull(Respaldo.leer("hola mundo"))
        assertNull(Respaldo.leer(""))
    }

    @Test fun textoDemasiadoGrandeSeRechaza() {
        assertNull(Respaldo.leer("GESTOR-TIEMPO 1\n" + "x".repeat(Respaldo.LIMITE_TEXTO)))
    }

    @Test fun soloCabeceraNoTraeDatos() {
        val d = Respaldo.leer("GESTOR-TIEMPO 1\n")
        assertNotNull(d)
        assertEquals(0, d!!.total)
    }

    @Test fun descartaLoImposible() {
        val d = Respaldo.leer(
            """
            GESTOR-TIEMPO 1
            R;$dia;90
            R;$dia;0
            R;$dia;5000
            R;1;60
            R;abc;60
            R;$dia
            C;2026-13;1
            C;2026-11;5000
            C;2026-11;3
            V;;x;y;-;-;0
            A;meta;999999
            A;desconocido;1
            Z;1;2
            """.trimIndent(),
        )!!
        assertEquals(1, d.registros.size)
        assertEquals(1, d.cursos.size)
        assertEquals(0, d.revisitas.size)
        assertEquals(0, d.ajustes.size)
        assertEquals(11, d.invalidas)
    }

    @Test fun recortaTextosLargos() {
        val nombre = "a".repeat(500)
        val d = Respaldo.leer("GESTOR-TIEMPO 1\nV;$nombre;;;-;-;0")!!
        assertEquals(60, d.revisitas.single().nombre.length)
    }
}
