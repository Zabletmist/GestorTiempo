package com.zabletmist.gestortiempo.data

import java.net.URLDecoder
import java.net.URLEncoder
import com.zabletmist.gestortiempo.dominio.Limites
import java.time.LocalDate

/**
 * Respaldo en texto plano (una línea por dato, campos separados por ';' y codificados).
 *
 * Versión 2 (la que se escribe ahora):
 *   GESTOR-TIEMPO 2
 *   R;20420;90                                         (registro: fecha, minutos)
 *   C;2026-11;2                                        (cursos: mes, cantidad)
 *   V;7;nombre;direccion;nota;proxima;ultima;estudio   (revisita; el 7 es su identificador en el archivo)
 *   H;7;20418;nota                                     (visita del historial: id de la revisita, fecha, nota)
 *   A;meta;40                                          (ajuste)
 *
 * Versión 1 (respaldos antiguos, se siguen aceptando): igual, pero la línea V no lleva identificador
 * y no existen líneas H. Al leerla, la «última visita» de cada revisita se convierte en una visita
 * del historial sin nota.
 *
 * Al leer se valida cada línea: lo inválido se descarta y se cuenta en [Datos.invalidas]. Nada de esto
 * toca la base de datos; la sustitución la hace el ViewModel dentro de una transacción.
 */
object Respaldo {
    private const val CABECERA = "GESTOR-TIEMPO"
    const val VERSION_ACTUAL = 2

    /** Tamaño máximo aceptado (caracteres) y líneas máximas. */
    const val LIMITE_TEXTO = 2_000_000
    private const val LIMITE_LINEAS = 100_000

    private val DIA_MIN = LocalDate.of(2000, 1, 1).toEpochDay()
    private val DIA_MAX = LocalDate.of(2100, 1, 1).toEpochDay()
    private val MES_VALIDO = Regex("^20\\d\\d-(0[1-9]|1[0-2])$")

    /**
     * Datos ya validados de un respaldo.
     * Los ids de [revisitas] son los del ARCHIVO (en la versión 1 se numeran 1, 2, 3…), no los de la base
     * de datos: al importar se asignan ids nuevos y [visitas] se enlaza con ellos mediante
     * [Visita.revisitaId]. Todas las visitas apuntan a una revisita que está en la lista.
     */
    class Datos(
        val registros: List<Registro>,
        val cursos: List<Cursos>,
        val revisitas: List<Revisita>,
        val visitas: List<Visita>,
        val ajustes: Map<String, String>,
        /** Líneas dañadas o con valores imposibles que se descartaron. */
        val invalidas: Int = 0,
        /** Versión del archivo leído (1 o 2). */
        val version: Int = VERSION_ACTUAL,
    ) {
        val total: Int get() = registros.size + cursos.size + revisitas.size + visitas.size

        /** Verdadero si todas las visitas apuntan a una revisita presente y los ids de revisita no se repiten. */
        fun relacionesCoherentes(): Boolean {
            val ids = revisitas.mapTo(HashSet()) { it.id }
            return ids.size == revisitas.size && visitas.all { it.revisitaId in ids }
        }
    }

    private fun cod(s: String) = URLEncoder.encode(s, "UTF-8")
    private fun dec(s: String) = URLDecoder.decode(s, "UTF-8")
    private fun opc(v: Long?) = v?.toString() ?: "-"

    /** Escribe un respaldo versión 2. Los ids de [revisitas] enlazan cada [Visita.revisitaId]. */
    fun generar(
        registros: List<Registro>,
        cursos: List<Cursos>,
        revisitas: List<Revisita>,
        ajustes: Map<String, String>,
        visitas: List<Visita> = emptyList(),
    ): String = buildString {
        append("$CABECERA $VERSION_ACTUAL\n")
        registros.forEach { append("R;${it.fecha};${it.minutos}\n") }
        cursos.forEach { append("C;${it.mes};${it.cantidad}\n") }
        revisitas.forEach {
            append(
                "V;${it.id};${cod(it.nombre)};${cod(it.direccion)};${cod(it.nota)};" +
                    "${opc(it.proxima)};${opc(it.ultima)};${if (it.estudio) 1 else 0}\n",
            )
        }
        visitas.forEach { append("H;${it.revisitaId};${it.fecha};${cod(it.nota)}\n") }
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
        "recordatorio", "anioEnero" -> valor.takeIf { it == "true" || it == "false" }
        else -> null
    }

    /**
     * Versión declarada en la primera línea: sin número cuenta como 1 (como antes), y cualquier número
     * que no sea 1 o 2 (por ejemplo un respaldo de una versión futura) devuelve null.
     */
    private fun versionDe(cabecera: String): Int? {
        if (!cabecera.startsWith(CABECERA)) return null
        return when (cabecera.removePrefix(CABECERA).trim()) {
            "", "1" -> 1
            "2" -> 2
            else -> null
        }
    }

    /**
     * Devuelve null si el texto no parece un respaldo de esta app, es de una versión desconocida o es
     * demasiado grande. Si lo parece, devuelve los datos válidos (puede que [Datos.total] sea 0).
     */
    fun leer(texto: String): Datos? {
        if (texto.length > LIMITE_TEXTO) return null
        val lineas = texto.lineSequence().map { it.trim() }.filter { it.isNotEmpty() }.toList()
        if (lineas.isEmpty() || lineas.size > LIMITE_LINEAS) return null
        val version = versionDe(lineas.first()) ?: return null

        val registros = mutableListOf<Registro>()
        val cursos = mutableListOf<Cursos>()
        val revisitas = mutableListOf<Revisita>()
        val visitas = mutableListOf<Visita>()
        val idsVistos = HashSet<Long>()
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
                        // La versión 2 antepone el identificador; la 1 no lo tiene (se numera aquí).
                        val d = if (version >= 2) 1 else 0
                        val id: Long? = if (version >= 2) {
                            p[1].toLongOrNull()?.takeIf { it >= 0 }
                        } else {
                            (revisitas.size + 1).toLong()
                        }
                        val nombre = dec(p[1 + d]).trim().take(Limites.NOMBRE_REVISITA_MAX)
                        if (id == null || nombre.isEmpty() || !idsVistos.add(id)) {
                            invalidas++
                        } else {
                            revisitas += Revisita(
                                id = id,
                                nombre = nombre,
                                direccion = dec(p[2 + d]).trim().take(Limites.DIRECCION_MAX),
                                nota = dec(p[3 + d]).trim().take(Limites.NOTA_MAX),
                                proxima = diaONulo(p[4 + d]),
                                ultima = diaONulo(p[5 + d]),
                                estudio = p[6 + d] == "1",
                            )
                        }
                    }
                    "H" -> {
                        // Solo existe en la versión 2; en la 1 es una línea desconocida.
                        val revisitaId = p[1].toLongOrNull()
                        val fecha = diaONulo(p[2])
                        if (version >= 2 && revisitaId != null && fecha != null) {
                            visitas += Visita(
                                revisitaId = revisitaId,
                                fecha = fecha,
                                nota = dec(p[3]).trim().take(Limites.NOTA_VISITA_MAX),
                            )
                        } else {
                            invalidas++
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

        if (version == 1) {
            // Respaldo antiguo: cada «última visita» pasa a ser una entrada del historial, sin nota.
            revisitas.forEach { r -> r.ultima?.let { visitas += Visita(revisitaId = r.id, fecha = it) } }
        } else {
            // Una visita cuya revisita no está (por ejemplo, su línea V estaba dañada) no se puede conservar.
            val antes = visitas.size
            visitas.retainAll { it.revisitaId in idsVistos }
            invalidas += antes - visitas.size
        }
        return Datos(registros, cursos, revisitas, visitas, ajustes, invalidas, version)
    }
}
