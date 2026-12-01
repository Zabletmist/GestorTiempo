package com.zabletmist.gestortiempo.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.room.withTransaction
import com.zabletmist.gestortiempo.Recordatorio
import com.zabletmist.gestortiempo.ResumenWidget
import com.zabletmist.gestortiempo.data.AjustesPrefs
import com.zabletmist.gestortiempo.data.AppDatabase
import com.zabletmist.gestortiempo.data.Cursos
import com.zabletmist.gestortiempo.data.Registro
import com.zabletmist.gestortiempo.data.Respaldo
import com.zabletmist.gestortiempo.data.Revisita
import com.zabletmist.gestortiempo.dominio.Ajustes
import com.zabletmist.gestortiempo.dominio.Estado
import com.zabletmist.gestortiempo.dominio.Limites
import com.zabletmist.gestortiempo.dominio.Progreso
import com.zabletmist.gestortiempo.dominio.aMapa
import com.zabletmist.gestortiempo.dominio.anioServicio
import com.zabletmist.gestortiempo.dominio.calcularProgreso
import com.zabletmist.gestortiempo.dominio.conMapa
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.YearMonth

/**
 * Estado de la app y eventos de la interfaz. Los cálculos viven en el paquete `dominio`,
 * los datos en `data`; aquí solo se coordinan.
 */
class MainViewModel(app: Application) : AndroidViewModel(app) {
    private val db = AppDatabase.obtener(app)
    private val dao = db.dao()
    private val prefs = AjustesPrefs(app)

    private val mes = MutableStateFlow(YearMonth.now())
    private val ajustes = MutableStateFlow(prefs.leer())
    private val _inicio = MutableStateFlow(prefs.inicioCronometro)
    private val anio = MutableStateFlow(anioServicio(YearMonth.now()))
    private val _pedirTerminar = MutableStateFlow(false)
    private val cursosMutex = Mutex()
    private var mesVisto = YearMonth.now()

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

    /** Al volver a la app: recarga el cronómetro y, si cambió el mes, pasa al mes nuevo. */
    fun alReanudar() {
        recargarCronometro()
        val hoy = YearMonth.now()
        if (hoy != mesVisto) {
            if (mes.value == mesVisto) mes.value = hoy
            mesVisto = hoy
        }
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

    /** Suma o resta cursos al mes que se está viendo. El candado evita perder pulsaciones rápidas. */
    fun cambiarCursos(delta: Int) = viewModelScope.launch {
        val clave = mes.value.toString()
        cursosMutex.withLock {
            val nuevo = ((dao.cursosActual(clave) ?: 0) + delta).coerceIn(0, Limites.CURSOS_MAX)
            dao.guardarCursos(Cursos(clave, nuevo))
        }
    }

    // ---- Revisitas ----

    fun guardarRevisita(r: Revisita) = viewModelScope.launch { dao.insertarRevisita(r) }

    fun borrarRevisita(r: Revisita) = viewModelScope.launch { dao.borrarRevisita(r) }

    fun marcarVisitada(r: Revisita) = viewModelScope.launch {
        dao.insertarRevisita(r.copy(ultima = LocalDate.now().toEpochDay(), proxima = null))
    }

    // ---- Ajustes ----

    private fun cambiarAjustes(nuevo: Ajustes) {
        prefs.guardar(nuevo)
        ajustes.value = nuevo
    }

    fun guardarNombre(texto: String) =
        cambiarAjustes(ajustes.value.copy(nombre = texto.take(Limites.NOMBRE_USUARIO_MAX)))

    fun cambiarMeta(horas: Int) {
        cambiarAjustes(ajustes.value.copy(metaHoras = horas.coerceIn(0, Limites.META_MAX_HORAS)))
        refrescarWidget()
    }

    fun alternarDia(dia: Int) {
        val dias = ajustes.value.dias
        cambiarAjustes(ajustes.value.copy(dias = if (dia in dias) dias - dia else dias + dia))
    }

    fun ponerTamano(indice: Int) =
        cambiarAjustes(ajustes.value.copy(tamano = indice.coerceIn(0, Limites.NIVELES_TAMANO - 1)))

    fun ponerTema(tema: Int) =
        cambiarAjustes(ajustes.value.copy(tema = tema.coerceIn(0, Limites.NIVELES_TEMA - 1)))

    fun ponerRecordatorio(activo: Boolean) {
        cambiarAjustes(ajustes.value.copy(recordatorio = activo))
        aplicarRecordatorio(activo)
    }

    private fun aplicarRecordatorio(activo: Boolean) {
        if (activo) Recordatorio.programar(getApplication()) else Recordatorio.cancelar(getApplication())
    }

    // ---- Cronómetro ----

    fun iniciarCronometro() {
        // Si ya hay una salida en curso (por ejemplo iniciada desde el widget), no se reinicia.
        prefs.inicioCronometro?.let { _inicio.value = it; return }
        val ahora = System.currentTimeMillis()
        prefs.inicioCronometro = ahora
        _inicio.value = ahora
        refrescarWidget()
    }

    fun limpiarCronometro() {
        prefs.inicioCronometro = null
        _inicio.value = null
        refrescarWidget()
    }

    /** El widget también puede iniciar el cronómetro: se vuelve a leer al abrir la app. */
    fun recargarCronometro() { _inicio.value = prefs.inicioCronometro }

    fun solicitarTerminar() { _pedirTerminar.value = true }

    fun consumirTerminar() { _pedirTerminar.value = false }

    // ---- Respaldo ----

    suspend fun exportar(): String = withContext(Dispatchers.IO) {
        Respaldo.generar(
            dao.todosRegistros(),
            dao.todosCursos(),
            dao.todasRevisitas(),
            ajustes.value.aMapa(),
        )
    }

    /** Reemplaza todos los datos actuales por los del respaldo ya validado (todo o nada). */
    suspend fun importar(datos: Respaldo.Datos): Boolean = withContext(Dispatchers.IO) {
        if (datos.total == 0) return@withContext false
        db.withTransaction {
            dao.borrarRegistros()
            dao.borrarCursos()
            dao.borrarRevisitas()
            datos.registros.forEach { dao.insertar(it.copy(id = 0)) }
            datos.cursos.forEach { dao.guardarCursos(it) }
            datos.revisitas.forEach { dao.insertarRevisita(it.copy(id = 0)) }
        }
        val nuevos = ajustes.value.conMapa(datos.ajustes)
        cambiarAjustes(nuevos)
        aplicarRecordatorio(nuevos.recordatorio)
        refrescarWidget()
        true
    }
}
