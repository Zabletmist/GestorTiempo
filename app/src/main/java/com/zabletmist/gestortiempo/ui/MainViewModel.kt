package com.zabletmist.gestortiempo.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.room.withTransaction
import com.zabletmist.gestortiempo.Recordatorio
import com.zabletmist.gestortiempo.ResumenWidget
import com.zabletmist.gestortiempo.data.AppDatabase
import com.zabletmist.gestortiempo.data.Cursos
import com.zabletmist.gestortiempo.data.Registro
import com.zabletmist.gestortiempo.data.Respaldo
import com.zabletmist.gestortiempo.data.Revisita
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.YearMonth

/** Ajustes personales. [dias] usa DayOfWeek: 1 = lunes ... 7 = domingo. */
data class Ajustes(
    val nombre: String = "",
    val metaHoras: Int = 0,
    val dias: Set<Int> = emptySet(),
    val recordatorio: Boolean = false,
    val tamano: Int = 0, // índice en ESCALAS
    val tema: Int = 0, // 0 = oscuro, 1 = claro, 2 = sistema
)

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

// ---------- Progreso del año de servicio (septiembre a agosto) ----------

/** El año de servicio se nombra por el año en que termina: sep 2025 – ago 2026 = 2026. */
fun anioServicio(m: YearMonth): Int = if (m.monthValue >= 9) m.year + 1 else m.year

data class MesTotal(val mes: YearMonth, val minutos: Int, val salidas: Int)

/** Lo que llevas este mes hasta hoy, frente a lo que llevabas el mes pasado a esta misma altura. */
data class Comparacion(val ahora: Int, val antes: Int)

data class Progreso(
    val anio: Int = anioServicio(YearMonth.now()),
    val meses: List<MesTotal> = emptyList(),
    val comparacion: Comparacion? = null,
) {
    val total: Int get() = meses.sumOf { it.minutos }
    val mejor: MesTotal? get() = meses.filter { it.minutos > 0 }.maxByOrNull { it.minutos }
    val promedioMensual: Int
        get() = meses.filter { it.minutos > 0 }.let { if (it.isEmpty()) 0 else it.sumOf { m -> m.minutos } / it.size }
    val promedioPorSalida: Int
        get() = meses.sumOf { it.salidas }.let { if (it == 0) 0 else total / it }
}

private fun calcularProgreso(anio: Int, registros: List<Registro>, mesPasado: List<Registro>): Progreso {
    val inicio = YearMonth.of(anio - 1, 9)
    val meses = (0..11).map { i ->
        val m = inicio.plusMonths(i.toLong())
        val delMes = registros.filter { it.fecha in m.atDay(1).toEpochDay()..m.atEndOfMonth().toEpochDay() }
        MesTotal(m, delMes.sumOf { it.minutos }, delMes.map { it.fecha }.distinct().size)
    }
    val hoy = LocalDate.now()
    val comparacion = if (anio == anioServicio(YearMonth.now()) && mesPasado.isNotEmpty()) {
        val actual = YearMonth.now()
        Comparacion(
            ahora = meses.firstOrNull { it.mes == actual }?.minutos ?: 0,
            antes = mesPasado
                .filter { LocalDate.ofEpochDay(it.fecha).dayOfMonth <= hoy.dayOfMonth }
                .sumOf { it.minutos },
        )
    } else {
        null
    }
    return Progreso(anio, meses, comparacion)
}

class MainViewModel(app: Application) : AndroidViewModel(app) {
    private val db = AppDatabase.obtener(app)
    private val dao = db.dao()
    private val prefs = app.getSharedPreferences("ajustes", 0)

    private val mes = MutableStateFlow(YearMonth.now())
    private val ajustes = MutableStateFlow(leerAjustes())
    private val _inicio = MutableStateFlow(leerInicio())
    private val anio = MutableStateFlow(anioServicio(YearMonth.now()))
    private val _pedirTerminar = MutableStateFlow(false)

    /** Momento (ms) en que se inició el cronómetro, o null si no está corriendo. */
    val inicioCronometro: StateFlow<Long?> = _inicio

    /** Se activa cuando el widget pide terminar la salida en curso. */
    val pedirTerminar: StateFlow<Boolean> = _pedirTerminar

    init {
        if (ajustes.value.recordatorio) Recordatorio.programar(app)
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    val estado: StateFlow<Estado> = mes.flatMapLatest { m ->
        combine(
            dao.registros(m.atDay(1).toEpochDay(), m.atEndOfMonth().toEpochDay()),
            dao.cursos(m.toString()),
            ajustes,
        ) { registros, cursos, aj -> Estado(m, registros, cursos ?: 0, aj) }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), Estado(ajustes = ajustes.value))

    val revisitas: StateFlow<List<Revisita>> = dao.revisitas()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    @OptIn(ExperimentalCoroutinesApi::class)
    val progreso: StateFlow<Progreso> = anio.flatMapLatest { a ->
        val pasado = YearMonth.now().minusMonths(1)
        combine(
            dao.registros(
                YearMonth.of(a - 1, 9).atDay(1).toEpochDay(),
                YearMonth.of(a, 8).atEndOfMonth().toEpochDay(),
            ),
            dao.registros(pasado.atDay(1).toEpochDay(), pasado.atEndOfMonth().toEpochDay()),
        ) { regs, prev -> calcularProgreso(a, regs, prev) }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), Progreso())

    private fun leerAjustes() = Ajustes(
        nombre = prefs.getString("nombre", "") ?: "",
        metaHoras = prefs.getInt("meta", 0),
        dias = (prefs.getString("dias", "") ?: "").split(",").mapNotNull { it.toIntOrNull() }.toSet(),
        recordatorio = prefs.getBoolean("recordatorio", false),
        tamano = prefs.getInt("tamano", 0).coerceIn(0, ESCALAS.size - 1),
        tema = prefs.getInt("tema", 0).coerceIn(0, 2),
    )

    private fun leerInicio(): Long? = prefs.getLong("inicio", 0L).takeIf { it > 0 }

    private fun refrescarWidget() = ResumenWidget.actualizar(getApplication())

    // ---- Navegación entre meses y años ----

    fun mesAnterior() { mes.value = mes.value.minusMonths(1) }

    fun mesSiguiente() {
        if (mes.value < YearMonth.now()) mes.value = mes.value.plusMonths(1)
    }

    fun irAMes(m: YearMonth) { mes.value = m }

    fun anioAnterior() { anio.value = anio.value - 1 }

    fun anioSiguiente() {
        if (anio.value < anioServicio(YearMonth.now())) anio.value = anio.value + 1
    }

    // ---- Registros de tiempo ----

    fun agregar(minutos: Int, fecha: LocalDate) = viewModelScope.launch {
        dao.insertar(Registro(fecha = fecha.toEpochDay(), minutos = minutos))
        refrescarWidget()
    }

    fun editar(registro: Registro, minutos: Int, fecha: LocalDate) = viewModelScope.launch {
        dao.actualizar(registro.copy(minutos = minutos, fecha = fecha.toEpochDay()))
        refrescarWidget()
    }

    fun borrar(registro: Registro) = viewModelScope.launch {
        dao.borrar(registro)
        refrescarWidget()
    }

    fun restaurar(registro: Registro) = viewModelScope.launch {
        dao.insertar(registro)
        refrescarWidget()
    }

    fun cambiarCursos(delta: Int) = viewModelScope.launch {
        val nuevo = (estado.value.cursos + delta).coerceAtLeast(0)
        dao.guardarCursos(Cursos(mes.value.toString(), nuevo))
    }

    // ---- Revisitas ----

    fun guardarRevisita(r: Revisita) = viewModelScope.launch { dao.insertarRevisita(r) }

    fun borrarRevisita(r: Revisita) = viewModelScope.launch { dao.borrarRevisita(r) }

    fun marcarVisitada(r: Revisita) = viewModelScope.launch {
        dao.insertarRevisita(r.copy(ultima = LocalDate.now().toEpochDay(), proxima = null))
    }

    // ---- Ajustes ----

    private fun cambiarAjustes(nuevo: Ajustes) { ajustes.value = nuevo }

    fun guardarNombre(texto: String) {
        prefs.edit().putString("nombre", texto).apply()
        cambiarAjustes(ajustes.value.copy(nombre = texto))
    }

    fun cambiarMeta(horas: Int) {
        val h = horas.coerceIn(0, 300)
        prefs.edit().putInt("meta", h).apply()
        cambiarAjustes(ajustes.value.copy(metaHoras = h))
        refrescarWidget()
    }

    fun alternarDia(dia: Int) {
        val nuevos = ajustes.value.dias.let { if (dia in it) it - dia else it + dia }
        prefs.edit().putString("dias", nuevos.sorted().joinToString(",")).apply()
        cambiarAjustes(ajustes.value.copy(dias = nuevos))
    }

    fun ponerTamano(indice: Int) {
        prefs.edit().putInt("tamano", indice).apply()
        cambiarAjustes(ajustes.value.copy(tamano = indice))
    }

    fun ponerTema(tema: Int) {
        prefs.edit().putInt("tema", tema).apply()
        cambiarAjustes(ajustes.value.copy(tema = tema))
    }

    fun ponerRecordatorio(activo: Boolean) {
        prefs.edit().putBoolean("recordatorio", activo).apply()
        cambiarAjustes(ajustes.value.copy(recordatorio = activo))
        if (activo) Recordatorio.programar(getApplication()) else Recordatorio.cancelar(getApplication())
    }

    // ---- Cronómetro ----

    fun iniciarCronometro() {
        val ahora = System.currentTimeMillis()
        prefs.edit().putLong("inicio", ahora).apply()
        _inicio.value = ahora
        refrescarWidget()
    }

    fun limpiarCronometro() {
        prefs.edit().remove("inicio").apply()
        _inicio.value = null
        refrescarWidget()
    }

    /** El widget también puede iniciar el cronómetro: se vuelve a leer al abrir la app. */
    fun recargarCronometro() { _inicio.value = leerInicio() }

    fun solicitarTerminar() { _pedirTerminar.value = true }

    fun consumirTerminar() { _pedirTerminar.value = false }

    // ---- Respaldo ----

    suspend fun exportar(): String = withContext(Dispatchers.IO) {
        val a = ajustes.value
        Respaldo.generar(
            dao.todosRegistros(),
            dao.todosCursos(),
            dao.todasRevisitas(),
            mapOf(
                "nombre" to a.nombre,
                "meta" to a.metaHoras.toString(),
                "dias" to a.dias.sorted().joinToString(","),
                "tamano" to a.tamano.toString(),
                "tema" to a.tema.toString(),
                "recordatorio" to a.recordatorio.toString(),
            ),
        )
    }

    /** Reemplaza todos los datos actuales por los del respaldo. Devuelve false si el texto no sirve. */
    suspend fun importar(texto: String): Boolean = withContext(Dispatchers.IO) {
        val datos = Respaldo.leer(texto) ?: return@withContext false
        db.withTransaction {
            dao.borrarRegistros()
            dao.borrarCursos()
            dao.borrarRevisitas()
            datos.registros.forEach { dao.insertar(it.copy(id = 0)) }
            datos.cursos.forEach { dao.guardarCursos(it) }
            datos.revisitas.forEach { dao.insertarRevisita(it.copy(id = 0)) }
        }
        val e = prefs.edit()
        datos.ajustes["nombre"]?.let { e.putString("nombre", it) }
        datos.ajustes["meta"]?.toIntOrNull()?.let { e.putInt("meta", it) }
        datos.ajustes["dias"]?.let { e.putString("dias", it) }
        datos.ajustes["tamano"]?.toIntOrNull()?.let { e.putInt("tamano", it) }
        datos.ajustes["tema"]?.toIntOrNull()?.let { e.putInt("tema", it) }
        datos.ajustes["recordatorio"]?.let { e.putBoolean("recordatorio", it == "true") }
        e.apply()
        ajustes.value = leerAjustes()
        if (ajustes.value.recordatorio) Recordatorio.programar(getApplication()) else Recordatorio.cancelar(getApplication())
        refrescarWidget()
        true
    }
}
