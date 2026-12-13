package com.zabletmist.gestortiempo.dominio

/** Fechas de seguimiento de una revisita (epochDay). */
data class Seguimiento(val ultima: Long?, val proxima: Long?)

/**
 * Qué pasa con `ultima` y `proxima` al registrar una visita hecha el día [fechaVisita]:
 * - `ultima` pasa a ser la fecha más reciente conocida (una visita antigua anotada tarde no la retrasa).
 * - `proxima` se limpia solo si ya no queda por delante (es anterior o igual a la visita registrada);
 *   una próxima visita futura se conserva.
 */
fun seguimientoTrasVisita(ultimaActual: Long?, proximaActual: Long?, fechaVisita: Long): Seguimiento =
    Seguimiento(
        ultima = if (ultimaActual == null) fechaVisita else maxOf(ultimaActual, fechaVisita),
        proxima = proximaActual?.takeIf { it > fechaVisita },
    )
