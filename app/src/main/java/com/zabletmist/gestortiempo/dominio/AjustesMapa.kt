package com.zabletmist.gestortiempo.dominio

/** Claves de los ajustes dentro del archivo de respaldo. */
internal fun Ajustes.aMapa(): Map<String, String> = mapOf(
    "nombre" to nombre,
    "meta" to metaHoras.toString(),
    "dias" to dias.sorted().joinToString(","),
    "tamano" to tamano.toString(),
    "tema" to tema.toString(),
    "recordatorio" to recordatorio.toString(),
    "anioEnero" to anioEnero.toString(),
)

/**
 * Aplica sobre estos ajustes los valores de [mapa] (ya validados por el respaldo).
 * Las claves que falten o no se entiendan dejan el valor actual.
 */
internal fun Ajustes.conMapa(mapa: Map<String, String>): Ajustes = copy(
    nombre = mapa["nombre"] ?: nombre,
    metaHoras = mapa["meta"]?.toIntOrNull()?.coerceIn(0, Limites.META_MAX_HORAS) ?: metaHoras,
    dias = mapa["dias"]?.let { texto ->
        texto.split(",").mapNotNull { it.toIntOrNull() }.filter { it in 1..7 }.toSet()
    } ?: dias,
    tamano = mapa["tamano"]?.toIntOrNull()?.coerceIn(0, Limites.NIVELES_TAMANO - 1) ?: tamano,
    tema = mapa["tema"]?.toIntOrNull()?.coerceIn(0, Limites.NIVELES_TEMA - 1) ?: tema,
    recordatorio = mapa["recordatorio"]?.let { it == "true" } ?: recordatorio,
    anioEnero = mapa["anioEnero"]?.let { it == "true" } ?: anioEnero,
)
