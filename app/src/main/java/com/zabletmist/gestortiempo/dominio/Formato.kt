package com.zabletmist.gestortiempo.dominio

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.Month
import java.time.YearMonth
import java.time.format.TextStyle
import java.util.Locale

internal val ES = Locale.forLanguageTag("es")

/** 90 -> "1 h 30 min", 120 -> "2 h", 45 -> "45 min". */
internal fun formatear(minutos: Int): String {
    val h = minutos / 60
    val m = minutos % 60
    return when {
        h > 0 && m > 0 -> "$h h $m min"
        h > 0 -> "$h h"
        else -> "$m min"
    }
}

// Los nombres se piden una sola vez: getDisplayName arma un formateador y consulta datos de idioma
// en cada llamada, y antes se llamaba por cada fila y en cada recomposición.
private val DIAS_CORTOS: Array<String> by lazy {
    Array(7) { i -> DayOfWeek.of(i + 1).getDisplayName(TextStyle.SHORT, ES).replaceFirstChar { it.uppercase() } }
}
private val MESES_CORTOS: Array<String> by lazy {
    Array(12) { i -> Month.of(i + 1).getDisplayName(TextStyle.SHORT, ES) }
}
private val MESES_COMPLETOS: Array<String> by lazy {
    Array(12) { i -> Month.of(i + 1).getDisplayName(TextStyle.FULL, ES) }
}

/** Carga los nombres de días y meses; se llama fuera del hilo principal para no pagarlo al abrir Inicio. */
internal fun calentarFormatos() {
    DIAS_CORTOS.size
    MESES_CORTOS.size
    MESES_COMPLETOS.size
}

internal fun nombreMes(mes: YearMonth): String =
    MESES_COMPLETOS[mes.monthValue - 1] + " de " + mes.year

internal fun nombreMesCorto(mes: YearMonth): String =
    MESES_CORTOS[mes.monthValue - 1].replaceFirstChar { it.uppercase() }

internal fun fechaCorta(f: LocalDate): String =
    "${DIAS_CORTOS[f.dayOfWeek.value - 1]} ${f.dayOfMonth} ${MESES_CORTOS[f.monthValue - 1]}"

internal fun fechaCorta(epochDay: Long): String = fechaCorta(LocalDate.ofEpochDay(epochDay))

/** Como [fechaCorta] pero con el año; sirve para el historial, que puede cruzar años. */
internal fun fechaConAnio(epochDay: Long): String =
    LocalDate.ofEpochDay(epochDay).let { "${fechaCorta(it)} ${it.year}" }

/** Milisegundos -> "h:mm:ss". */
internal fun reloj(ms: Long): String {
    val s = (ms / 1000).coerceAtLeast(0)
    return "%d:%02d:%02d".format(s / 3600, (s % 3600) / 60, s % 60)
}

/** Minutos transcurridos desde [inicio], redondeados, entre 1 y [Limites.MINUTOS_MAX_DIA]. */
internal fun minutosDesde(inicio: Long, ahora: Long = System.currentTimeMillis()): Int =
    (((ahora - inicio) + 30_000) / 60_000)
        .coerceIn(1L, Limites.MINUTOS_MAX_DIA.toLong())
        .toInt()
