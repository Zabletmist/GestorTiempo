package com.zabletmist.gestortiempo.data

import java.security.GeneralSecurityException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RespaldoCifradoTest {
    private val clave = "clave-segura-2026".toCharArray()
    private val texto = "GESTOR-TIEMPO 2\nR;20420;90\nA;nombre;Abner\n"

    @Test fun cifrarYDescifrarConservaElTexto() {
        val archivo = RespaldoCifrado.cifrar(texto, clave)
        assertTrue(RespaldoCifrado.esCifrado(archivo))
        assertEquals(texto, RespaldoCifrado.descifrar(archivo, clave))
        assertFalse(String(archivo).contains("GESTOR-TIEMPO"))
    }

    @Test fun cadaExportacionUsaSaltYVectorDiferentes() {
        val uno = RespaldoCifrado.cifrar(texto, clave)
        val dos = RespaldoCifrado.cifrar(texto, clave)
        assertFalse(uno.contentEquals(dos))
        assertEquals(texto, RespaldoCifrado.descifrar(uno, clave))
        assertEquals(texto, RespaldoCifrado.descifrar(dos, clave))
    }

    @Test(expected = GeneralSecurityException::class)
    fun contraseñaIncorrectaSeRechaza() {
        RespaldoCifrado.descifrar(RespaldoCifrado.cifrar(texto, clave), "otra-clave-segura".toCharArray())
    }

    @Test(expected = GeneralSecurityException::class)
    fun archivoAlteradoSeRechaza() {
        val archivo = RespaldoCifrado.cifrar(texto, clave)
        archivo[archivo.lastIndex] = (archivo.last().toInt() xor 1).toByte()
        RespaldoCifrado.descifrar(archivo, clave)
    }

    @Test(expected = IllegalArgumentException::class)
    fun noAceptaContrasenasCortas() {
        RespaldoCifrado.cifrar(texto, "corta".toCharArray())
    }

    @Test fun losRespaldosDeTextoPlanoNoSeConfundenConCifrados() {
        assertFalse(RespaldoCifrado.esCifrado(texto.toByteArray()))
        assertEquals(2, Respaldo.leer(texto)?.version)
    }
}
