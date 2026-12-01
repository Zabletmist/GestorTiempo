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
)

/** Lo que muestra la pantalla de Inicio: un mes, sus registros y los ajustes. */
data class Estado(
    val mes: YearMonth = YearMonth.now(),
    val registros: List<Registro> = emptyList(),
    val cursos: Int = 0,
    val ajustes: Ajustes = Ajustes(),
) {
    val esMesActual: Boolean get() = mes == YearMonth.now()
    val totalMinutos: Int get() = registros.sumOf { it.minutos }
    val diasActivos: Int get() = registros.map { it.fecha }.distinct().size
    val nombre: String get() = ajustes.nombre.trim()
}
