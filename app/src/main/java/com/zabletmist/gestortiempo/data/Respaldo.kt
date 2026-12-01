package com.zabletmist.gestortiempo.data

import java.net.URLDecoder
import java.net.URLEncoder
import com.zabletmist.gestortiempo.dominio.Limites
import java.time.LocalDate

/**
 * Respaldo en texto plano (una línea por dato, campos separados por ';' y codificados).
 * Ejemplo:
 *   GESTOR-TIEMPO 1
 *   R;20420;90          (registro: fecha, minutos)
 *   C;2026-11;2         (cursos: mes, cantidad)
 *   V;nombre;direccion;nota;proxima;ultima;estudio
 *   A;meta;40           (ajuste)
 *
 * Al leer se valida cada línea: lo inválido se descarta y se cuenta en [Datos.invalidas].
 */
object Respaldo {
    private const val CABECERA = "GESTOR-TIEMPO"

    /** Tamaño máximo aceptado (caracteres) y líneas máximas. */
    const val LIMITE_TEXTO = 2_000_000
    private const val LIMITE_LINEAS = 100_000

    private val DIA_MIN = LocalDate.of(2000, 1, 1).toEpochDay()
    private val DIA_MAX = LocalDate.of(2100, 1, 1).toEpochDay()
    private val MES_VALIDO = Regex("^20\\d\\d-(0[1-9]|1[0-2])$")

    class Datos(
        val registros: List<Registro>,
        val cursos: List<Cursos>,
        val revisitas: List<Revisita>,
        val ajustes: Map<String, String>,
        /** Líneas dañadas o con valores imposibles que se descartaron. */
        val invalidas: Int = 0,
    ) {
        val total: Int get() = registros.size + cursos.size + revisitas.size
    }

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

    private fun diaONulo(texto: String): Long? =
        texto.toLongOrNull()?.takeIf { it in DIA_MIN..DIA_MAX }

    /** Valida un ajuste; devuelve el valor limpio o null si no es válido. */
    private fun ajusteValido(clave: String, valor: String): String? = when (clave) {
        "nombre" -> valor.take(Limites.NOMBRE_USUARIO_MAX)
        "meta" -> valor.toIntOrNull()?.takeIf { it in 0..Limites.META_MAX_HORAS }?.toString()
        "dias" -> {
            val dias = if (valor.isEmpty()) emptyList() else valor.split(",").map { it.toIntOrNull() }
            if (dias.all { it != null && it in 1..7 }) dias.joinToString(",") else null
        }
        "tamano" -> valor.toIntOrNull()?.takeIf { it in 0 until Limites.NIVELES_TAMANO }?.toString()
        "tema" -> valor.toIntOrNull()?.takeIf { it in 0 until Limites.NIVELES_TEMA }?.toString()
        "recordatorio" -> valor.takeIf { it == "true" || it == "false" }
        else -> null
    }

    /**
     * Devuelve null si el texto no parece un respaldo de esta app o es demasiado grande.
     * Si lo parece, devuelve los datos válidos (puede que [Datos.total] sea 0).
     */
    fun leer(texto: String): Datos? {
        if (texto.length > LIMITE_TEXTO) return null
        val lineas = texto.lineSequence().map { it.trim() }.filter { it.isNotEmpty() }.toList()
        if (lineas.isEmpty() || !lineas.first().startsWith(CABECERA) || lineas.size > LIMITE_LINEAS) return null

        val registros = mutableListOf<Registro>()
        val cursos = mutableListOf<Cursos>()
        val revisitas = mutableListOf<Revisita>()
        val ajustes = mutableMapOf<String, String>()
        var invalidas = 0

        for (linea in lineas.drop(1)) {
            val p = linea.split(";")
            try {
                when (p[0]) {
                    "R" -> {
                        val fecha = diaONulo(p[1])
                        val minutos = p[2].toIntOrNull()
                        if (fecha != null && minutos != null && minutos in 1..Limites.MINUTOS_MAX_DIA) {
                            registros += Registro(fecha = fecha, minutos = minutos)
                        } else {
                            invalidas++
                        }
                    }
                    "C" -> {
                        val cantidad = p[2].toIntOrNull()
                        if (MES_VALIDO.matches(p[1]) && cantidad != null && cantidad in 0..Limites.CURSOS_MAX) {
                            cursos += Cursos(mes = p[1], cantidad = cantidad)
                        } else {
                            invalidas++
                        }
                    }
                    "V" -> {
                        val nombre = dec(p[1]).trim().take(Limites.NOMBRE_REVISITA_MAX)
                        if (nombre.isEmpty()) {
                            invalidas++
                        } else {
                            revisitas += Revisita(
                                nombre = nombre,
                                direccion = dec(p[2]).trim().take(Limites.DIRECCION_MAX),
                                nota = dec(p[3]).trim().take(Limites.NOTA_MAX),
                                proxima = diaONulo(p[4]),
                                ultima = diaONulo(p[5]),
                                estudio = p[6] == "1",
                            )
                        }
                    }
                    "A" -> {
                        val limpio = ajusteValido(p[1], dec(p[2]))
                        if (limpio != null) ajustes[p[1]] = limpio else invalidas++
                    }
                    else -> invalidas++
                }
            } catch (e: Exception) {
                invalidas++
            }
        }
        return Datos(registros, cursos, revisitas, ajustes, invalidas)
    }
}
