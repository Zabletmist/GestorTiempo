package com.zabletmist.gestortiempo.dominio

import org.junit.Assert.assertTrue
import org.junit.Test

class ResumenTextoTest {
    @Test fun incluyeNombreTiempoYCursos() {
        val e = Estado(
            registros = listOf(com.zabletmist.gestortiempo.data.Registro(fecha = 1, minutos = 90)),
            cursos = 2,
            ajustes = Ajustes(nombre = " Ana "),
        )
        val t = resumenTexto(e)
        assertTrue(t.startsWith("Ana — "))
        assertTrue(t.contains("Tiempo: 1 h 30 min"))
        assertTrue(t.endsWith("Cursos bíblicos: 2"))
    }

    @Test fun sinNombreNoPoneGuion() {
        assertTrue(!resumenTexto(Estado()).contains("—"))
    }
}
