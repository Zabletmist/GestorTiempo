package com.zabletmist.gestortiempo.dominio

import com.zabletmist.gestortiempo.data.Registro
import java.time.YearMonth

/** Ajustes personales. [dias] usa DayOfWeek: 1 = lunes ... 7 = domingo. */
data class Ajustes(
    val nombre: String = "",
    val metaHoras: Int = 0,
    val dias: Set<Int> = emptySet(),
    val recordatorio: Boolean = false,
    val tamano: Int = 0, // índice del tamaño de letra
    val tema: Int = 0, // 0 = oscuro, 1 = claro, 2 = sistema
    val anioEnero: Boolean = false, // false: año de servicio (sep-ago); true: enero-diciembre
)

/** Lo que necesita la actividad raíz: tema y tamaño de letra, nada más. */
data class Apariencia(val tema: Int = 0, val tamano: Int = 0)

fun Ajustes.apariencia(): Apariencia = Apariencia(tema = tema, tamano = tamano)

/** Lo que muestra la pantalla de Inicio: un mes, sus registros y los ajustes. */
data class Estado(
    val mes: YearMonth = YearMonth.now(),
    val registros: List<Registro> = emptyList(),
    val cursos: Int = 0,
    val ajustes: Ajustes = Ajustes(),
) {
    val esMesActual: Boolean get() = mes == YearMonth.now()

    // Se calculan una sola vez al crear el estado (en el hilo del flujo, no al componer la interfaz).
    val totalMinutos: Int = registros.sumOf { it.minutos }
    val diasActivos: Int = registros.mapTo(HashSet()) { it.fecha }.size
    val nombre: String = ajustes.nombre.trim()
}
