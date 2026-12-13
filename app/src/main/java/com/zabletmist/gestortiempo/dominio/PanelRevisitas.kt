package com.zabletmist.gestortiempo.dominio

import com.zabletmist.gestortiempo.data.Revisita
import java.text.Normalizer

/** Filtros del panel de revisitas. */
enum class FiltroRevisitas(val etiqueta: String) {
    TODAS("Todas"),
    PENDIENTES("Pendientes"),
    ATRASADAS("Atrasadas"),
    HOY("Hoy"),
    ESTUDIOS("Estudios"),
    SIN_FECHA("Sin fecha"),
}

/** Números de la cabecera del panel. */
data class ResumenPanel(val atrasadas: Int, val hoy: Int, val proximas: Int)

/** [hoy] es un epochDay. Atrasada: próxima anterior a hoy. Próxima: posterior a hoy. */
fun resumenPanel(lista: List<Revisita>, hoy: Long): ResumenPanel {
    var atrasadas = 0
    var deHoy = 0
    var proximas = 0
    for (r in lista) {
        val p = r.proxima ?: continue
        when {
            p < hoy -> atrasadas++
            p == hoy -> deHoy++
            else -> proximas++
        }
    }
    return ResumenPanel(atrasadas, deHoy, proximas)
}

/** Pendiente = toca visitarla hoy o ya se pasó. Es lo mismo que cuenta la insignia de la barra. */
fun esPendiente(r: Revisita, hoy: Long): Boolean = r.proxima != null && r.proxima <= hoy

private val MARCAS = Regex("\\p{InCombiningDiacriticalMarks}+")

/** Minúsculas y sin acentos, para que «jose» encuentre «José». */
internal fun normalizarBusqueda(texto: String): String =
    MARCAS.replace(Normalizer.normalize(texto, Normalizer.Form.NFD), "").lowercase(ES)

private fun cumpleFiltro(r: Revisita, filtro: FiltroRevisitas, hoy: Long): Boolean = when (filtro) {
    FiltroRevisitas.TODAS -> true
    FiltroRevisitas.PENDIENTES -> esPendiente(r, hoy)
    FiltroRevisitas.ATRASADAS -> r.proxima != null && r.proxima < hoy
    FiltroRevisitas.HOY -> r.proxima == hoy
    FiltroRevisitas.ESTUDIOS -> r.estudio
    FiltroRevisitas.SIN_FECHA -> r.proxima == null
}

/**
 * Aplica el [filtro] y la [consulta] (nombre, dirección y nota general; todas las palabras deben aparecer).
 * Conserva el orden de [lista].
 */
fun filtrarRevisitas(
    lista: List<Revisita>,
    filtro: FiltroRevisitas,
    consulta: String,
    hoy: Long,
): List<Revisita> {
    val palabras = normalizarBusqueda(consulta).split(' ', '\t', '\n').filter { it.isNotEmpty() }
    if (filtro == FiltroRevisitas.TODAS && palabras.isEmpty()) return lista
    return lista.filter { r ->
        cumpleFiltro(r, filtro, hoy) && (
            palabras.isEmpty() || normalizarBusqueda("${r.nombre} ${r.direccion} ${r.nota}").let { texto ->
                palabras.all { texto.contains(it) }
            }
            )
    }
}
