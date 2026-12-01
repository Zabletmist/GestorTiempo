package com.zabletmist.gestortiempo.dominio

/** Texto que se copia o comparte al final del mes. */
internal fun resumenTexto(e: Estado): String {
    val nombre = if (e.nombre.isBlank()) "" else "${e.nombre} — "
    return "$nombre${nombreMes(e.mes)}\n" +
        "Tiempo: ${formatear(e.totalMinutos)}\n" +
        "Cursos bíblicos: ${e.cursos}"
}
