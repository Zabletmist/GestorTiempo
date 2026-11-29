package com.zabletmist.gestortiempo.data

import java.net.URLDecoder
import java.net.URLEncoder

/**
 * Respaldo en texto plano (una línea por dato, campos separados por ';' y codificados).
 * Ejemplo:
 *   GESTOR-TIEMPO 1
 *   R;20420;90          (registro: fecha, minutos)
 *   C;2026-11;2         (cursos: mes, cantidad)
 *   V;nombre;direccion;nota;proxima;ultima;estudio
 *   A;meta;40           (ajuste)
 */
object Respaldo {
    private const val CABECERA = "GESTOR-TIEMPO"

    class Datos(
        val registros: List<Registro>,
        val cursos: List<Cursos>,
        val revisitas: List<Revisita>,
        val ajustes: Map<String, String>,
    )

    private fun cod(s: String) = URLEncoder.encode(s, "UTF-8")
    private fun dec(s: String) = URLDecoder.decode(s, "UTF-8")
    private fun opc(v: Long?) = v?.toString() ?: "-"

    fun generar(
        registros: List<Registro>,
        cursos: List<Cursos>,
        revisitas: List<Revisita>,
        ajustes: Map<String, String>,
    ): String = buildString {
        append("$CABECERA 1\n")
        registros.forEach { append("R;${it.fecha};${it.minutos}\n") }
        cursos.forEach { append("C;${it.mes};${it.cantidad}\n") }
        revisitas.forEach {
            append(
                "V;${cod(it.nombre)};${cod(it.direccion)};${cod(it.nota)};" +
                    "${opc(it.proxima)};${opc(it.ultima)};${if (it.estudio) 1 else 0}\n",
            )
        }
        ajustes.forEach { (k, v) -> append("A;$k;${cod(v)}\n") }
    }

    /** Devuelve null si el texto no parece un respaldo de esta app. */
    fun leer(texto: String): Datos? {
        val lineas = texto.lineSequence().map { it.trim() }.filter { it.isNotEmpty() }.toList()
        if (lineas.isEmpty() || !lineas.first().startsWith(CABECERA)) return null
        val registros = mutableListOf<Registro>()
        val cursos = mutableListOf<Cursos>()
        val revisitas = mutableListOf<Revisita>()
        val ajustes = mutableMapOf<String, String>()
        for (linea in lineas.drop(1)) {
            val p = linea.split(";")
            try {
                when (p[0]) {
                    "R" -> registros += Registro(fecha = p[1].toLong(), minutos = p[2].toInt())
                    "C" -> cursos += Cursos(mes = p[1], cantidad = p[2].toInt())
                    "V" -> revisitas += Revisita(
                        nombre = dec(p[1]),
                        direccion = dec(p[2]),
                        nota = dec(p[3]),
                        proxima = p[4].toLongOrNull(),
                        ultima = p[5].toLongOrNull(),
                        estudio = p[6] == "1",
                    )
                    "A" -> ajustes[p[1]] = dec(p[2])
                }
            } catch (e: Exception) {
                // Línea dañada: se ignora y se sigue con las demás.
            }
        }
        return Datos(registros, cursos, revisitas, ajustes)
    }
}
