package com.zabletmist.gestortiempo.dominio

import java.time.LocalDate

/** Porcentaje de la meta mensual cumplido (puede pasar de 100; tope 999). */
internal fun porcentajeMeta(totalMinutos: Int, metaHoras: Int): Int =
    if (metaHoras <= 0) 0 else (totalMinutos * 100L / (metaHoras * 60L)).coerceAtMost(999).toInt()

/**
 * Cuántas salidas quedan en el mes según los días elegidos.
 * Hoy cuenta solo si es día de salida y todavía no hay un registro de hoy.
 */
internal fun salidasRestantes(estado: Estado, hoy: LocalDate = LocalDate.now()): Int {
    val hoyYaRegistrado = estado.registros.any { it.fecha == hoy.toEpochDay() }
    val fin = estado.mes.atEndOfMonth()
    var cuenta = 0
    var d = hoy
    while (!d.isAfter(fin)) {
        val esHoyHecho = d == hoy && hoyYaRegistrado
        if (d.dayOfWeek.value in estado.ajustes.dias && !esHoyHecho) cuenta++
        d = d.plusDays(1)
    }
    return cuenta
}

/** Lo que muestra la tarjeta de meta. */
data class ResumenMeta(
    val totalMinutos: Int,
    val metaHoras: Int,
    /** Entre 0 y 1, para la barra. */
    val avance: Float,
    val porcentaje: Int,
    val mensaje: String,
)

/** Devuelve null si no hay meta definida. */
internal fun resumenMeta(estado: Estado, hoy: LocalDate = LocalDate.now()): ResumenMeta? {
    val metaHoras = estado.ajustes.metaHoras
    if (metaHoras <= 0) return null

    val total = estado.totalMinutos
    val falta = (metaHoras * 60 - total).coerceAtLeast(0)
    val mensaje = when {
        falta == 0 -> "¡Meta cumplida!"
        !estado.esMesActual -> "Faltaron ${formatear(falta)}."
        estado.ajustes.dias.isEmpty() ->
            "Faltan ${formatear(falta)}. Elige los días en que sales para calcular tu ritmo."
        else -> {
            val salidas = salidasRestantes(estado, hoy)
            if (salidas == 0) {
                "Faltan ${formatear(falta)}, pero no te quedan salidas este mes con tus días."
            } else {
                val porSalida = (falta + salidas - 1) / salidas
                "Faltan ${formatear(falta)}. Te quedan $salidas " +
                    "${if (salidas == 1) "salida" else "salidas"}: " +
                    "unos ${formatear(porSalida)} en cada una."
            }
        }
    }
    return ResumenMeta(
        totalMinutos = total,
        metaHoras = metaHoras,
        avance = (total.toFloat() / (metaHoras * 60)).coerceIn(0f, 1f),
        porcentaje = porcentajeMeta(total, metaHoras),
        mensaje = mensaje,
    )
}
