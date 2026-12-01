package com.zabletmist.gestortiempo.dominio

import java.time.LocalDate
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

internal fun nombreMes(mes: YearMonth): String =
    mes.month.getDisplayName(TextStyle.FULL, ES) + " de " + mes.year

internal fun nombreMesCorto(mes: YearMonth): String =
    mes.month.getDisplayName(TextStyle.SHORT, ES).replaceFirstChar { it.uppercase() }

internal fun fechaCorta(f: LocalDate): String {
    val dia = f.dayOfWeek.getDisplayName(TextStyle.SHORT, ES).replaceFirstChar { it.uppercase() }
    val mes = f.month.getDisplayName(TextStyle.SHORT, ES)
    return "$dia ${f.dayOfMonth} $mes"
}

internal fun fechaCorta(epochDay: Long): String = fechaCorta(LocalDate.ofEpochDay(epochDay))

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
