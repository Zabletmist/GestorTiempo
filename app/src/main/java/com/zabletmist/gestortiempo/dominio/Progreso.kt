package com.zabletmist.gestortiempo.dominio

import com.zabletmist.gestortiempo.data.Registro
import java.time.LocalDate
import java.time.YearMonth

/** El año de servicio se nombra por el año en que termina: sep 2025 – ago 2026 = 2026. */
fun anioServicio(m: YearMonth): Int = if (m.monthValue >= 9) m.year + 1 else m.year

/** Año que contiene a [m]: de servicio (sep-ago) o, si [iniciaEnero], el año calendario. */
fun anioDe(m: YearMonth, iniciaEnero: Boolean): Int = if (iniciaEnero) m.year else anioServicio(m)

/** Primer mes del año [anio] según la forma de contarlo. */
fun inicioAnio(anio: Int, iniciaEnero: Boolean): YearMonth =
    if (iniciaEnero) YearMonth.of(anio, 1) else YearMonth.of(anio - 1, 9)

data class MesTotal(val mes: YearMonth, val minutos: Int, val salidas: Int)

/** Lo que llevas este mes hasta hoy, frente a lo que llevabas el mes pasado a esta misma altura. */
data class Comparacion(val ahora: Int, val antes: Int)

data class Progreso(
    val anio: Int = anioServicio(YearMonth.now()),
    val meses: List<MesTotal> = emptyList(),
    val comparacion: Comparacion? = null,
    val iniciaEnero: Boolean = false,
) {
    val total: Int get() = meses.sumOf { it.minutos }
    val mejor: MesTotal? get() = meses.filter { it.minutos > 0 }.maxByOrNull { it.minutos }
    val promedioMensual: Int
        get() = meses.filter { it.minutos > 0 }.let { activos ->
            if (activos.isEmpty()) 0 else activos.sumOf { it.minutos } / activos.size
        }
    val promedioPorSalida: Int
        get() = meses.sumOf { it.salidas }.let { salidas -> if (salidas == 0) 0 else total / salidas }
}

/**
 * Calcula el año [anio] (de servicio, septiembre a agosto, o enero a diciembre) a partir de sus [registros].
 * [mesPasado] son los registros del mes anterior al actual, para compararlos a la misma altura.
 */
fun calcularProgreso(
    anio: Int,
    registros: List<Registro>,
    mesPasado: List<Registro>,
    hoy: LocalDate = LocalDate.now(),
    iniciaEnero: Boolean = false,
): Progreso {
    val inicio = inicioAnio(anio, iniciaEnero)
    val meses = (0..11).map { i ->
        val m = inicio.plusMonths(i.toLong())
        val rango = m.atDay(1).toEpochDay()..m.atEndOfMonth().toEpochDay()
        val delMes = registros.filter { it.fecha in rango }
        MesTotal(m, delMes.sumOf { it.minutos }, delMes.map { it.fecha }.distinct().size)
    }
    val actual = YearMonth.from(hoy)
    val comparacion = if (anio == anioDe(actual, iniciaEnero) && mesPasado.isNotEmpty()) {
        Comparacion(
            ahora = meses.firstOrNull { it.mes == actual }?.minutos ?: 0,
            antes = mesPasado
                .filter { LocalDate.ofEpochDay(it.fecha).dayOfMonth <= hoy.dayOfMonth }
                .sumOf { it.minutos },
        )
    } else {
        null
    }
    return Progreso(anio, meses, comparacion, iniciaEnero)
}
