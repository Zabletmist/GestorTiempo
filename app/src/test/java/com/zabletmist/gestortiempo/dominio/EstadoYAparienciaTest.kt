package com.zabletmist.gestortiempo.dominio

import com.zabletmist.gestortiempo.data.Registro
import java.time.YearMonth
import org.junit.Assert.assertEquals
import org.junit.Test

class EstadoYAparienciaTest {
    private val mes = YearMonth.of(2026, 11)

    @Test fun totalYDiasSeCalculanUnaVezAlCrearElEstado() {
        val e = Estado(
            mes = mes,
            registros = listOf(
                Registro(fecha = 1, minutos = 30),
                Registro(fecha = 1, minutos = 60),
                Registro(fecha = 2, minutos = 15),
            ),
        )
        assertEquals(105, e.totalMinutos)
        assertEquals(2, e.diasActivos)
    }

    @Test fun copiarElEstadoRecalculaLosTotales() {
        val e = Estado(mes = mes, registros = listOf(Registro(fecha = 1, minutos = 30)))
        val otro = e.copy(registros = listOf(Registro(fecha = 3, minutos = 45), Registro(fecha = 4, minutos = 5)))
        assertEquals(50, otro.totalMinutos)
        assertEquals(2, otro.diasActivos)
        assertEquals(30, e.totalMinutos)
    }

    @Test fun estadoVacioEstaEnCero() {
        val e = Estado()
        assertEquals(0, e.totalMinutos)
        assertEquals(0, e.diasActivos)
    }

    @Test fun elNombreSeLimpiaAlCrearElEstado() {
        assertEquals("Ana", Estado(ajustes = Ajustes(nombre = "  Ana ")).nombre)
    }

    @Test fun aparienciaSoloDependeDeTemaYTamano() {
        val a = Ajustes(nombre = "Ana", metaHoras = 30, dias = setOf(1, 2), recordatorio = true, tamano = 2, tema = 1)
        assertEquals(Apariencia(tema = 1, tamano = 2), a.apariencia())
    }

    @Test fun cambiarOtrosAjustesNoCambiaLaApariencia() {
        // Es lo que permite que MainActivity no se recomponga al cambiar el nombre, la meta o los días.
        val a = Ajustes(tema = 2, tamano = 1)
        val b = a.copy(nombre = "Otro", metaHoras = 50, dias = setOf(3), recordatorio = true)
        assertEquals(a.apariencia(), b.apariencia())
    }

    @Test fun cambiarElTemaOElTamanoSiCambiaLaApariencia() {
        val a = Ajustes(tema = 0, tamano = 0)
        assertEquals(false, a.apariencia() == a.copy(tema = 1).apariencia())
        assertEquals(false, a.apariencia() == a.copy(tamano = 1).apariencia())
    }
}
