package com.zabletmist.gestortiempo.dominio

/** Límites de los datos. Se usan en la interfaz, en los ajustes y al validar un respaldo. */
object Limites {
    /** Un día tiene 24 h; se guarda como máximo 23 h 59 min por registro. */
    const val MINUTOS_MAX_DIA = 24 * 60 - 1
    const val PASO_MINUTOS = 5

    const val META_MAX_HORAS = 300
    const val PASO_META_HORAS = 5

    const val CURSOS_MAX = 999

    const val NOMBRE_USUARIO_MAX = 40
    const val NOMBRE_REVISITA_MAX = 60
    const val DIRECCION_MAX = 120
    const val NOTA_MAX = 400
    const val NOTA_VISITA_MAX = 400
    const val BUSQUEDA_MAX = 60

    /** Niveles de tamaño de letra y de tema (ver ESCALAS en la interfaz). */
    const val NIVELES_TAMANO = 3
    const val NIVELES_TEMA = 3
}
