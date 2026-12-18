package com.zabletmist.gestortiempo.data

import android.content.Context
import com.zabletmist.gestortiempo.dominio.Ajustes
import com.zabletmist.gestortiempo.dominio.Limites

/**
 * Único lugar que lee y escribe SharedPreferences (ajustes y cronómetro).
 * La app, el widget y el recordatorio usan esta clase, así las claves no se repiten.
 */
class AjustesPrefs(contexto: Context) {
    private val prefs = contexto.applicationContext
        .getSharedPreferences(ARCHIVO, Context.MODE_PRIVATE)

    fun leer(): Ajustes = Ajustes(
        nombre = prefs.getString(NOMBRE, "") ?: "",
        metaHoras = prefs.getInt(META, 0).coerceIn(0, Limites.META_MAX_HORAS),
        dias = (prefs.getString(DIAS, "") ?: "")
            .split(",").mapNotNull { it.toIntOrNull() }.filter { it in 1..7 }.toSet(),
        recordatorio = prefs.getBoolean(RECORDATORIO, false),
        tamano = prefs.getInt(TAMANO, 0).coerceIn(0, Limites.NIVELES_TAMANO - 1),
        tema = prefs.getInt(TEMA, 0).coerceIn(0, Limites.NIVELES_TEMA - 1),
        anioEnero = prefs.getBoolean(ANIO_ENERO, false),
    )

    fun guardar(a: Ajustes) {
        prefs.edit()
            .putString(NOMBRE, a.nombre)
            .putInt(META, a.metaHoras)
            .putString(DIAS, a.dias.sorted().joinToString(","))
            .putBoolean(RECORDATORIO, a.recordatorio)
            .putInt(TAMANO, a.tamano)
            .putInt(TEMA, a.tema)
            .putBoolean(ANIO_ENERO, a.anioEnero)
            .apply()
    }

    /** Momento (ms) en que se inició la salida en curso, o null si no hay ninguna. */
    var inicioCronometro: Long?
        get() = prefs.getLong(INICIO, 0L).takeIf { it > 0 }
        set(valor) {
            val edicion = prefs.edit()
            if (valor == null) edicion.remove(INICIO) else edicion.putLong(INICIO, valor)
            edicion.apply()
        }

    private companion object {
        const val ARCHIVO = "ajustes"
        const val NOMBRE = "nombre"
        const val META = "meta"
        const val DIAS = "dias"
        const val RECORDATORIO = "recordatorio"
        const val TAMANO = "tamano"
        const val TEMA = "tema"
        const val ANIO_ENERO = "anio_enero"
        const val INICIO = "inicio"
    }
}
