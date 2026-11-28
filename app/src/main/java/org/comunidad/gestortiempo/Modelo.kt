package org.comunidad.gestortiempo

import java.time.LocalDate
import java.time.YearMonth
import java.util.Locale

data class Registro(val fecha: String, val tiempo: String)
data class MesGuardado(val tiempo: String, val estudios: Int)
data class Usuario(
    val nombre: String,
    val historial: MutableList<Registro> = mutableListOf(),
    val mensual: MutableMap<String, MesGuardado> = linkedMapOf(),
    var mesActual: String? = null,
    var modo: String = "automatico",
    var diaReinicio: Int = 1,
    var cursos: Int = 0
) {
    fun totalMinutos() = historial.sumOf { minutos(it.tiempo) }
    fun revisarMes(): Boolean {
        val periodo = periodoActual()
        if (mesActual == null) {
            mesActual = periodo
            return true
        }
        if (modo == "automatico" && mesActual != periodo) {
            archivar(periodo)
            return true
        }
        return false
    }
    private fun periodoActual(): String {
        val hoy = LocalDate.now()
        val corte = diaReinicio.coerceIn(1, 31)
        val periodo = if (modo == "manual" || hoy.dayOfMonth >= corte) YearMonth.from(hoy)
                      else YearMonth.from(hoy).minusMonths(1)
        return periodo.toString()
    }
    fun reiniciar() = archivar(periodoActual())
    private fun archivar(nuevo: String) {
        mesActual?.let { mensual[it] = MesGuardado(
            "${totalMinutos()/60}.${(totalMinutos()%60).toString().padStart(2,'0')}", cursos
        ) }
        historial.clear()
        mesActual = nuevo
    }
}

internal fun minutos(valor: String): Int {
    val p = valor.split(".")
    return (p.getOrNull(0)?.toIntOrNull() ?: 0) * 60 + (p.getOrNull(1)?.toIntOrNull() ?: 0)
}
internal fun tiempo(h: Int, m: Int): String =
    buildList { if (h > 0) add("$h h"); if (m > 0 || isEmpty()) add("$m min") }.joinToString(" ")
internal fun tiempoTexto(s: String): String {
    val n = minutos(s); return tiempo(n / 60, n % 60)
}
internal fun mesTexto(key: String): String = try {
    val ym = YearMonth.parse(key)
    val nombre = ym.month.getDisplayName(java.time.format.TextStyle.FULL, Locale("es"))
    "$nombre de ${ym.year}"
} catch (_: Exception) { key }

