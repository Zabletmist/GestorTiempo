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
import com.zabletmist.gestortiempo.data.PapeleraRevisitas
import com.zabletmist.gestortiempo.data.Registro
import com.zabletmist.gestortiempo.data.Respaldo
import com.zabletmist.gestortiempo.data.Revisita
import com.zabletmist.gestortiempo.data.Visita
import com.zabletmist.gestortiempo.dominio.Ajustes
import com.zabletmist.gestortiempo.dominio.Apariencia
import com.zabletmist.gestortiempo.dominio.Estado
import com.zabletmist.gestortiempo.dominio.Limites
import com.zabletmist.gestortiempo.dominio.Progreso
import com.zabletmist.gestortiempo.dominio.aMapa
import com.zabletmist.gestortiempo.dominio.anioDe
import com.zabletmist.gestortiempo.dominio.inicioAnio
import com.zabletmist.gestortiempo.dominio.apariencia
import com.zabletmist.gestortiempo.dominio.calentarFormatos
import com.zabletmist.gestortiempo.dominio.calcularProgreso
import com.zabletmist.gestortiempo.dominio.conMapa
import com.zabletmist.gestortiempo.dominio.seguimientoTrasVisita
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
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
    private val anio = MutableStateFlow(anioDe(YearMonth.now(), ajustes.value.anioEnero))
    private val _pedirTerminar = MutableStateFlow(false)
    private val _hoy = MutableStateFlow(LocalDate.now().toEpochDay())
    private val cursosMutex = Mutex()

    /** Serializa borrar, restaurar, editar e importar revisitas: así Deshacer nunca se adelanta al borrado. */
    private val revisitasMutex = Mutex()
    private val papelera = PapeleraRevisitas()
    private var mesVisto = YearMonth.now()

    /** El día de hoy (epochDay). Se renueva al volver a la app; el panel y la insignia lo comparten. */
    val hoy: StateFlow<Long> = _hoy

    /** Momento (ms) en que se inició el cronómetro, o null si no está corriendo. */
    val inicioCronometro: StateFlow<Long?> = _inicio

    /** Se activa cuando el widget pide terminar la salida en curso. */
    val pedirTerminar: StateFlow<Boolean> = _pedirTerminar

    init {
        if (ajustes.value.recordatorio) Recordatorio.programar(app)
        // Los nombres de días y meses se cargan aquí, fuera del hilo principal, no al abrir Inicio.
        viewModelScope.launch(Dispatchers.Default) { calentarFormatos() }
    }

    /**
     * Solo tema y tamaño de letra: es lo único que observa MainActivity. Viene del mismo flujo de
     * ajustes que usa [estado] (no es otra fuente de verdad) pero solo emite si esos dos valores cambian.
     */
    val apariencia: StateFlow<Apariencia> = ajustes
        .map { it.apariencia() }
        .distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.Eagerly, ajustes.value.apariencia())

    @OptIn(ExperimentalCoroutinesApi::class)
    val estado: StateFlow<Estado> = mes.flatMapLatest { m ->
        combine(
            dao.registros(m.atDay(1).toEpochDay(), m.atEndOfMonth().toEpochDay()),
            dao.cursos(m.toString()),
            ajustes,
        ) { registros, cursos, aj -> Estado(m, registros, cursos ?: 0, aj) }
    }.stateIn(viewModelScope, SharingStarted.Lazily, Estado(ajustes = ajustes.value))

    /**
     * Lista completa de revisitas: solo se consulta mientras la pestaña Revisitas la observa.
     * `null` significa que todavía se está cargando (no es lo mismo que «no hay revisitas»).
     */
    val revisitas: StateFlow<List<Revisita>?> = dao.revisitas()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    /** Número de revisitas pendientes (hoy o atrasadas), contado en SQL, para la insignia de la barra. */
    @OptIn(ExperimentalCoroutinesApi::class)
    val pendientes: StateFlow<Int> = _hoy
        .flatMapLatest { dia -> dao.contarPendientes(dia) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)

    /** Historial de una revisita, el más reciente primero. */
    fun visitasDe(revisitaId: Long): Flow<List<Visita>> = dao.visitasDe(revisitaId)

    /** Mes del registro más antiguo (o el actual si no hay ninguno): no tiene sentido retroceder más allá. */
    val primerMes: StateFlow<YearMonth> = dao.primerRegistro()
        .map { dia -> dia?.let { minOf(YearMonth.from(LocalDate.ofEpochDay(it)), YearMonth.now()) } ?: YearMonth.now() }
        .distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.Eagerly, YearMonth.now())

    @OptIn(ExperimentalCoroutinesApi::class)
    val progreso: StateFlow<Progreso> = combine(anio, ajustes.map { it.anioEnero }.distinctUntilChanged()) { a, enero -> a to enero }
        .flatMapLatest { (a, enero) ->
        val pasado = YearMonth.now().minusMonths(1)
        val inicio = inicioAnio(a, enero)
        combine(
            dao.registros(inicio.atDay(1).toEpochDay(), inicio.plusMonths(11).atEndOfMonth().toEpochDay()),
            dao.registros(pasado.atDay(1).toEpochDay(), pasado.atEndOfMonth().toEpochDay()),
        ) { regs, prev -> calcularProgreso(a, regs, prev, iniciaEnero = enero) }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), Progreso())

    private fun refrescarWidget() = ResumenWidget.actualizar(getApplication())

    // ---- Navegación entre meses y años ----

    fun mesAnterior() {
        if (mes.value > primerMes.value) mes.value = mes.value.minusMonths(1)
    }

    fun mesSiguiente() {
        if (mes.value < YearMonth.now()) mes.value = mes.value.plusMonths(1)
    }

    fun irAMes(m: YearMonth) { mes.value = m }

    fun anioAnterior() {
        if (anio.value > anioDe(primerMes.value, ajustes.value.anioEnero)) anio.value = anio.value - 1
    }

    fun anioSiguiente() {
        if (anio.value < anioDe(YearMonth.now(), ajustes.value.anioEnero)) anio.value = anio.value + 1
    }

    /** Al volver a la app: recarga el cronómetro y, si cambió el mes, pasa al mes nuevo. */
    fun alReanudar() {
        recargarCronometro()
        _hoy.value = LocalDate.now().toEpochDay()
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

    /** Crea una revisita nueva o guarda los datos de una existente (sin tocar su historial). */
    fun guardarRevisita(r: Revisita) = viewModelScope.launch {
        revisitasMutex.withLock {
            if (r.id == 0L) {
                dao.guardarRevisita(r)
            } else {
                dao.editarRevisita(r.id, r.nombre, r.direccion, r.nota, r.proxima, r.estudio)
            }
        }
    }

    /**
     * Borra la revisita y deja guardada una copia (con su historial) para [deshacerEliminacion].
     * Quien llame debe terminar con [deshacerEliminacion] o [descartarEliminacion].
     */
    suspend fun borrarRevisita(r: Revisita) {
        revisitasMutex.withLock {
            val borrada = db.withTransaction {
                val actual = dao.revisita(r.id) ?: r
                val visitas = dao.visitasDeActual(r.id)
                dao.borrarRevisita(actual) // ON DELETE CASCADE borra también sus visitas
                PapeleraRevisitas.Eliminada(actual, visitas)
            }
            papelera.guardar(borrada.revisita, borrada.visitas)
        }
    }

    /** Vuelve a poner la revisita borrada y todo su historial. No hace nada si ya no está guardada. */
    fun deshacerEliminacion(id: Long) = viewModelScope.launch {
        revisitasMutex.withLock {
            val guardada = papelera.obtener(id)
            if (guardada != null) {
                db.withTransaction {
                    dao.guardarRevisita(guardada.revisita)
                    dao.restaurarVisitas(guardada.visitas)
                }
                papelera.descartar(id)
            }
        }
    }

    /** El borrado ya no se puede deshacer: se olvida la copia temporal. */
    fun descartarEliminacion(id: Long) = viewModelScope.launch {
        revisitasMutex.withLock { papelera.descartar(id) }
    }

    /**
     * Anota una visita hecha el día [fecha]. Dentro de una transacción: guarda la visita, deja `ultima` en
     * la fecha más reciente y limpia `proxima` solo si ya no queda por delante de esa visita.
     */
    fun registrarVisita(revisitaId: Long, fecha: LocalDate, nota: String) = viewModelScope.launch {
        revisitasMutex.withLock {
            db.withTransaction {
                val actual = dao.revisita(revisitaId)
                if (actual != null) {
                    val dia = fecha.toEpochDay()
                    dao.insertarVisita(
                        Visita(revisitaId = revisitaId, fecha = dia, nota = nota.trim().take(Limites.NOTA_VISITA_MAX)),
                    )
                    val seguimiento = seguimientoTrasVisita(actual.ultima, actual.proxima, dia)
                    dao.actualizarSeguimiento(revisitaId, seguimiento.ultima, seguimiento.proxima)
                }
            }
        }
    }

    /** Borra una visita del historial y recalcula `ultima` con las que quedan. */
    fun borrarVisita(visita: Visita) = viewModelScope.launch {
        revisitasMutex.withLock {
            db.withTransaction {
                dao.borrarVisita(visita)
                val actual = dao.revisita(visita.revisitaId)
                if (actual != null) {
                    dao.actualizarSeguimiento(actual.id, dao.fechaUltimaVisita(actual.id), actual.proxima)
                }
            }
        }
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

    fun ponerAnioEnero(enero: Boolean) {
        if (enero == ajustes.value.anioEnero) return
        anio.value = anioDe(YearMonth.now(), enero)
        cambiarAjustes(ajustes.value.copy(anioEnero = enero))
    }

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
        // Una sola transacción de lectura: el archivo refleja un único instante y sus visitas
        // siempre tienen su revisita.
        db.withTransaction {
            Respaldo.generar(
                registros = dao.todosRegistros(),
                cursos = dao.todosCursos(),
                revisitas = dao.todasRevisitas(),
                ajustes = ajustes.value.aMapa(),
                visitas = dao.todasVisitas(),
            )
        }
    }

    /**
     * Reemplaza todos los datos actuales por los del respaldo ya validado (todo o nada: si algo falla,
     * la transacción se deshace y los datos actuales quedan como estaban). Primero se restauran los
     * contactos, que reciben ids nuevos, y después sus visitas, enlazadas con esos ids.
     */
    suspend fun importar(datos: Respaldo.Datos): Boolean = withContext(Dispatchers.IO) {
        if (datos.total == 0 || !datos.relacionesCoherentes()) return@withContext false
        revisitasMutex.withLock {
            db.withTransaction {
                dao.borrarVisitas()
                dao.borrarRegistros()
                dao.borrarCursos()
                dao.borrarRevisitas()
                datos.registros.forEach { dao.insertar(it.copy(id = 0)) }
                datos.cursos.forEach { dao.guardarCursos(it) }
                val idsNuevos = HashMap<Long, Long>()
                datos.revisitas.forEach { idsNuevos[it.id] = dao.insertarRevisitaNueva(it.copy(id = 0)) }
                datos.visitas.forEach { v ->
                    val idNuevo = checkNotNull(idsNuevos[v.revisitaId]) { "Visita sin su revisita en el respaldo" }
                    dao.insertarVisita(v.copy(id = 0, revisitaId = idNuevo))
                }
            }
            papelera.limpiar() // lo que esperaba un «Deshacer» ya no pertenece a los datos nuevos
        }
        val nuevos = ajustes.value.conMapa(datos.ajustes)
        cambiarAjustes(nuevos)
        aplicarRecordatorio(nuevos.recordatorio)
        refrescarWidget()
        true
    }
}
