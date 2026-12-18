package com.zabletmist.gestortiempo.data

import java.nio.charset.StandardCharsets
import java.security.GeneralSecurityException
import java.security.SecureRandom
import javax.crypto.AEADBadTagException
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

/** Capa opcional de cifrado para los archivos de respaldo. El formato de datos interno no cambia. */
object RespaldoCifrado {
    const val LONGITUD_MINIMA_CONTRASENA = 12
    private const val ITERACIONES = 210_000
    private const val SALT_BYTES = 16
    private const val IV_BYTES = 12
    private const val TAG_BITS = 128
    private const val CABECERA_BYTES = 4 + 1 + 4 + SALT_BYTES + IV_BYTES
    private val MAGIC = byteArrayOf(0x47, 0x54, 0x42, 0x4b) // GTBK
    private val random = SecureRandom()

    fun esCifrado(datos: ByteArray): Boolean = datos.size >= MAGIC.size &&
        MAGIC.indices.all { datos[it] == MAGIC[it] }

    @Throws(GeneralSecurityException::class)
    fun cifrar(texto: String, contrasena: CharArray): ByteArray {
        require(contrasena.size >= LONGITUD_MINIMA_CONTRASENA) { "La contraseña es demasiado corta" }
        val salt = ByteArray(SALT_BYTES).also(random::nextBytes)
        val iv = ByteArray(IV_BYTES).also(random::nextBytes)
        val clave = derivar(contrasena, salt, ITERACIONES)
        return run {
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.ENCRYPT_MODE, clave, GCMParameterSpec(TAG_BITS, iv))
            val cifrado = cipher.doFinal(texto.toByteArray(StandardCharsets.UTF_8))
            java.io.ByteArrayOutputStream(CABECERA_BYTES + cifrado.size).use { salida ->
                java.io.DataOutputStream(salida).use { datos ->
                    datos.write(MAGIC)
                    datos.writeByte(1)
                    datos.writeInt(ITERACIONES)
                    datos.write(salt)
                    datos.write(iv)
                    datos.write(cifrado)
                }
                salida.toByteArray()
            }
        }
    }

    @Throws(GeneralSecurityException::class)
    fun descifrar(archivo: ByteArray, contrasena: CharArray): String {
        if (!esCifrado(archivo) || archivo.size <= CABECERA_BYTES + 16) {
            throw GeneralSecurityException("Formato de respaldo cifrado no válido")
        }
        val entrada = java.io.DataInputStream(archivo.inputStream())
        val magic = ByteArray(MAGIC.size).also(entrada::readFully)
        if (!magic.contentEquals(MAGIC) || entrada.readUnsignedByte() != 1) {
            throw GeneralSecurityException("Versión de respaldo cifrado no compatible")
        }
        val iteraciones = entrada.readInt()
        if (iteraciones !in 100_000..300_000) throw GeneralSecurityException("Parámetros de cifrado no válidos")
        val salt = ByteArray(SALT_BYTES).also(entrada::readFully)
        val iv = ByteArray(IV_BYTES).also(entrada::readFully)
        val cifrado = ByteArray(entrada.available()).also(entrada::readFully)
        val clave = derivar(contrasena, salt, iteraciones)
        return try {
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.DECRYPT_MODE, clave, GCMParameterSpec(TAG_BITS, iv))
            String(cipher.doFinal(cifrado), StandardCharsets.UTF_8)
        } catch (e: AEADBadTagException) {
            throw GeneralSecurityException("Contraseña incorrecta o archivo alterado", e)
        } finally {
            salt.fill(0)
            iv.fill(0)
            cifrado.fill(0)
        }
    }

    private fun derivar(contrasena: CharArray, salt: ByteArray, iteraciones: Int): SecretKeySpec {
        val spec = PBEKeySpec(contrasena, salt, iteraciones, 256)
        return try {
            val bytes = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
            SecretKeySpec(bytes, "AES").also { bytes.fill(0) }
        } finally {
            spec.clearPassword()
        }
    }
}
