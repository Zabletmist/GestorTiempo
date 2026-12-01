package com.zabletmist.gestortiempo.dominio

import java.time.YearMonth
import java.time.ZonedDateTime

/**
 * Próximo recordatorio de informe: el último día del mes a las 8:00 p. m.
 * Si ya pasó (o falta menos de un minuto), el del mes siguiente.
 */
internal fun proximoRecordatorio(ahora: ZonedDateTime): ZonedDateTime {
    fun ultimoDia(mes: YearMonth) = mes.atEndOfMonth().atTime(20, 0).atZone(ahora.zone)

    val mes = YearMonth.from(ahora)
    val esteMes = ultimoDia(mes)
    return if (esteMes.isBefore(ahora.plusSeconds(60))) ultimoDia(mes.plusMonths(1)) else esteMes
}
