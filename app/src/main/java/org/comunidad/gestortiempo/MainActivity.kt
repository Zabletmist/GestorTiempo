package org.comunidad.gestortiempo

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.BackHandler
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.LocalDate
import java.time.format.DateTimeFormatter

private val Fondo = Color(0xFF121216)
private val Morado = Color(0xFF8000EA)
private val MoradoClaro = Color(0xFFB65DFF)
private val Superficie = Color(0xFF2E2E36)
private val Texto = Color(0xFFEBEBF2)
private val Tenue = Color(0xFF9999A6)
private val Rojo = Color(0xFFBF333F)

private enum class Pantalla { INICIO, CREAR, ELEGIR, SESION, ACTUALIZAR, VER, HISTORIAL, OPCIONES }

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val repo = Repositorio(this)
        setContent { GestorTiempo(repo) }
    }
}

@Composable
private fun GestorTiempo(repo: Repositorio) {
    var pantalla by remember { mutableStateOf(Pantalla.INICIO) }
    var usuarios by remember { mutableStateOf(repo.cargar()) }
    var activo by remember { mutableStateOf<Usuario?>(null) }
    var escala by remember { mutableFloatStateOf(repo.escala()) }
    var mensaje by remember { mutableStateOf("") }
    var mensajeCursos by remember { mutableStateOf("") }
    var dialogo by remember { mutableStateOf<String?>(null) }
    var seleccionado by remember { mutableIntStateOf(-1) }
    var nombreInput by remember { mutableStateOf("") }
    var horas by remember { mutableStateOf("") }
    var mins by remember { mutableStateOf("") }
    var cursos by remember { mutableStateOf("") }
    var dia by remember { mutableStateOf("1") }
    var modoTemporal by remember { mutableStateOf("automatico") }
    var editHoras by remember { mutableStateOf("") }
    var editMinutos by remember { mutableStateOf("") }
    var errorEdicion by remember { mutableStateOf("") }
    val ctx = LocalContext.current
    val exportarRespaldo = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri: Uri? ->
        if (uri == null) {
            mensaje = "Creación del respaldo cancelada"
        } else {
            mensaje = try {
                val salida = ctx.contentResolver.openOutputStream(uri)
                    ?: error("No se pudo abrir el destino")
                salida.use { it.write(repo.leerDatosParaRespaldo().toByteArray(Charsets.UTF_8)) }
                "Respaldo guardado correctamente"
            } catch (_: Exception) {
                "No se pudo guardar el respaldo"
            }
        }
    }

    LaunchedEffect(pantalla, activo?.nombre) {
        if (pantalla == Pantalla.SESION || pantalla == Pantalla.VER || pantalla == Pantalla.HISTORIAL) {
            val usuario = activo
            if (usuario != null && usuario.revisarMes()) {
                repo.guardar(usuario)
                usuarios = repo.cargar()
            }
        }
    }

    fun refrescar() { usuarios = repo.cargar() }
    fun guardarActivo() { activo?.let { repo.guardar(it); refrescar() } }
    fun copiar(texto: String) {
        val cb = ctx.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        cb.setPrimaryClip(ClipData.newPlainText("Resumen", texto))
        mensaje = "Resumen copiado"
    }
    fun volver() { mensaje = ""; pantalla = when (pantalla) {
        Pantalla.CREAR, Pantalla.ELEGIR -> Pantalla.INICIO
        Pantalla.SESION -> Pantalla.ELEGIR
        else -> Pantalla.SESION
    } }

    BackHandler(pantalla != Pantalla.INICIO) { volver() }

    MaterialTheme(colorScheme = darkColorScheme(
        background = Fondo, surface = Superficie, primary = Morado, onPrimary = Texto,
        onBackground = Texto, onSurface = Texto, secondary = MoradoClaro, error = Rojo
    )) {
        Surface(Modifier.fillMaxSize(), color = Fondo) {
            Column(
                Modifier.fillMaxSize().safeDrawingPadding().verticalScroll(rememberScrollState()).padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                @Composable fun titulo(t: String) {
                    Text(t, color = Texto, fontSize = (22 * escala).sp, fontWeight = FontWeight.Bold,
                        modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp))
                }
                @Composable fun subtitulo(t: String) {
                    Text(t, color = Tenue, fontSize = (14 * escala).sp, modifier = Modifier.fillMaxWidth())
                }
                @Composable fun boton(t: String, secundario: Boolean = false, peligro: Boolean = false, modifier: Modifier = Modifier.fillMaxWidth(), onClick: () -> Unit) {
                    Button(onClick = onClick, modifier = modifier.height(50.dp),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = when { peligro -> Rojo; secundario -> Superficie; else -> Morado },
                            contentColor = if (secundario) Tenue else Texto
                        )) { Text(t, fontSize = (16 * escala).sp, fontWeight = FontWeight.Bold) }
                }
                @Composable fun campo(valor: String, cambio: (String) -> Unit, pista: String, numerico: Boolean = false, modifier: Modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(value = valor, onValueChange = cambio, label = { Text(pista) },
                        modifier = modifier, singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = if (numerico) KeyboardType.Number else KeyboardType.Text),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = MoradoClaro, unfocusedBorderColor = Superficie,
                            focusedTextColor = Texto, unfocusedTextColor = Texto,
                            focusedLabelColor = MoradoClaro, unfocusedLabelColor = Tenue
                        ))
                }
                @Composable fun aviso() {
                    if (mensaje.isNotBlank()) Text(mensaje, color = MoradoClaro, fontSize = (13 * escala).sp)
                }

                when (pantalla) {
                    Pantalla.INICIO -> {
                        titulo("Gestor del Tiempo de Predicación")
                        Spacer(Modifier.height(35.dp))
                        boton("Crear usuario") { nombreInput = ""; mensaje = ""; pantalla = Pantalla.CREAR }
                        boton("Iniciar sesión con un usuario") { mensaje = ""; refrescar(); pantalla = Pantalla.ELEGIR }
                        boton("Hacer respaldo", true) {
                            if (repo.tieneUsuarios()) exportarRespaldo.launch(repo.nombreRespaldo())
                            else mensaje = "Todavía no hay datos para respaldar"
                        }
                        aviso()
                        Spacer(Modifier.height(10.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            boton("A−", true, modifier = Modifier.weight(1f)) { escala = (listOf(0.85f, 1f, 1.15f, 1.3f).let { l -> l[(l.indexOf(escala).coerceAtLeast(0)-1).coerceAtLeast(0)] }); repo.escala(escala) }
                            Text("  Tamaño de letra  ", color = Tenue, modifier = Modifier.weight(1f))
                            boton("A+", true, modifier = Modifier.weight(1f)) { escala = (listOf(0.85f, 1f, 1.15f, 1.3f).let { l -> l[(l.indexOf(escala).coerceAtLeast(0)+1).coerceAtMost(3)] }); repo.escala(escala) }
                        }
                        Spacer(Modifier.height(35.dp))
                        boton("Salir", true) { (ctx as? ComponentActivity)?.finish() }
                    }
                    Pantalla.CREAR -> {
                        titulo("Crear usuario")
                        campo(nombreInput, { nombreInput = it }, "Nombre de usuario")
                        aviso()
                        boton("Crear") {
                            val n = nombreInput.trim()
                            when {
                                n.isEmpty() -> mensaje = "El nombre no puede estar vacío"
                                repo.cargar().any { it.nombre == n } -> mensaje = "Ese nombre ya existe"
                                else -> { repo.guardar(Usuario(n)); refrescar(); mensaje = ""; pantalla = Pantalla.ELEGIR }
                            }
                        }
                        boton("Volver", true) { volver() }
                        boton("Salir", true) { (ctx as? ComponentActivity)?.finish() }
                    }
                    Pantalla.ELEGIR -> {
                        titulo("Elige un usuario")
                        if (usuarios.isEmpty()) subtitulo("Todavía no hay usuarios registrados")
                        usuarios.forEach { u ->
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Button(onClick = {
                                    activo = u; u.revisarMes(); repo.guardar(u); mensaje = ""; pantalla = Pantalla.SESION
                                }, modifier = Modifier.weight(3f), colors = ButtonDefaults.buttonColors(containerColor = Superficie)) {
                                    Text(u.nombre, modifier = Modifier.fillMaxWidth(), color = Texto)
                                }
                                Button(onClick = { dialogo = "usuario:${u.nombre}" }, modifier = Modifier.weight(1f),
                                    colors = ButtonDefaults.buttonColors(containerColor = Rojo)) { Text("Borrar") }
                            }
                        }
                        boton("Volver", true) { volver() }
                        boton("Salir", true) { (ctx as? ComponentActivity)?.finish() }
                    }
                    Pantalla.SESION -> {
                        val u = activo
                        titulo("Bienvenido/a ${u?.nombre.orEmpty()}")
                        Spacer(Modifier.height(24.dp))
                        boton("Actualizar estadísticas") {
                            horas = ""
                            mins = ""
                            cursos = u?.cursos?.toString() ?: "0"
                            mensaje = ""
                            mensajeCursos = ""
                            pantalla = Pantalla.ACTUALIZAR
                        }
                        boton("Ver estadísticas") { mensaje = ""; pantalla = Pantalla.VER }
                        boton("Historial mensual") { mensaje = ""; pantalla = Pantalla.HISTORIAL }
                        boton("Opciones") { modoTemporal = u?.modo ?: "automatico"; dia = u?.diaReinicio?.toString() ?: "1"; mensaje = ""; pantalla = Pantalla.OPCIONES }
                        Spacer(Modifier.height(24.dp))
                        boton("Volver", true) { volver() }
                        boton("Salir", true) { (ctx as? ComponentActivity)?.finish() }
                    }
                    Pantalla.ACTUALIZAR -> {
                        val u = activo!!
                        titulo("Actualizar estadísticas")
                        subtitulo("¿Cuánto tiempo predicaste hoy?")
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            campo(horas, { horas = it.filter(Char::isDigit) }, "Horas", true, Modifier.weight(1f))
                            campo(mins, { mins = it.filter(Char::isDigit) }, "Minutos", true, Modifier.weight(1f))
                        }
                        aviso()
                        boton("Guardar") {
                            val h = horas.toIntOrNull(); val m = mins.toIntOrNull()
                            if (h == null || m == null) mensaje = "Escribe solo números en Horas y Minutos"
                            else if (m > 59) mensaje = "Los minutos deben estar entre 0 y 59"
                            else {
                                u.revisarMes()
                                u.historial += Registro(LocalDate.now().format(DateTimeFormatter.ofPattern("dd/MM/yyyy")), "$h.${m.toString().padStart(2,'0')}")
                                guardarActivo(); mensaje = "Estadísticas actualizadas"
                            }
                        }
                        subtitulo("¿Cuántos cursos bíblicos llevas ahora?")
                        campo(cursos, { cursos = it.filter(Char::isDigit) }, "Cursos bíblicos", true)
                        boton("Guardar cursos") {
                            val c = cursos.toIntOrNull()
                            if (c == null) mensajeCursos = "Escribe solo un número"
                            else {
                                u.cursos = c
                                guardarActivo()
                                mensajeCursos = "Cursos bíblicos actualizados"
                            }
                        }
                        if (mensajeCursos.isNotBlank()) {
                            Text(mensajeCursos, color = MoradoClaro, fontSize = (13 * escala).sp)
                        }
                        boton("Volver", true) { volver() }
                        boton("Salir", true) { (ctx as? ComponentActivity)?.finish() }
                    }
                    Pantalla.VER -> {
                        val u = activo!!
                        val total = u.totalMinutos()
                        titulo("Ver estadísticas")
                        subtitulo("Total de este mes: ${tiempo(total/60,total%60)}\nCursos bíblicos: ${u.cursos}")
                        Row(Modifier.fillMaxWidth()) {
                            Text("Fecha", Modifier.weight(1f), color = MoradoClaro)
                            Text("Tiempo", Modifier.weight(1f), color = MoradoClaro)
                            Text("Acciones", Modifier.weight(1.2f), color = MoradoClaro)
                        }
                        u.historial.forEachIndexed { i, r ->
                            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                Text(r.fecha, Modifier.weight(1f), color = Texto, fontSize = 12.sp)
                                Text(tiempoTexto(r.tiempo), Modifier.weight(1f), color = Texto, fontSize = 12.sp)
                                Text("Editar", Modifier.weight(0.6f).clickable {
                                    seleccionado = i
                                    val p = r.tiempo.split(".")
                                    editHoras = p[0]
                                    editMinutos = p.getOrElse(1) { "00" }
                                    errorEdicion = ""
                                    dialogo = "editar"
                                }, color = MoradoClaro)
                                Text("Borrar", Modifier.weight(0.6f).clickable { seleccionado = i; dialogo = "borrar-registro" }, color = Color(0xFFFF777F))
                            }
                            HorizontalDivider(color = Superficie)
                        }
                        boton("Copiar resumen") {
                            val mes = u.mesActual?.let(::mesTexto).orEmpty()
                            copiar("${u.nombre} — $mes\nTiempo: ${tiempo(total/60,total%60)}\nCursos bíblicos: ${u.cursos}")
                        }
                        aviso()
                        boton("Volver", true) { volver() }
                        boton("Salir", true) { (ctx as? ComponentActivity)?.finish() }
                    }
                    Pantalla.HISTORIAL -> {
                        val u = activo!!
                        titulo("Historial mensual")
                        if (u.mensual.isEmpty()) subtitulo("Todavía no hay meses anteriores registrados")
                        else {
                            val mejor = u.mensual.maxByOrNull { minutos(it.value.tiempo) }
                            if (mejor != null) subtitulo("Mes en que más predicaste: ${mesTexto(mejor.key)} (${tiempoTexto(mejor.value.tiempo)})")
                        }
                        u.mensual.keys.sortedDescending().forEach { mes ->
                            val r = u.mensual[mes]!!
                            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                Text(mesTexto(mes), Modifier.weight(1f), color = Texto, fontSize = 12.sp)
                                Text("${tiempoTexto(r.tiempo)} · ${r.estudios} cursos", Modifier.weight(1f), color = Texto, fontSize = 12.sp)
                                Text("Copiar", Modifier.clickable {
                                    copiar("${u.nombre} — ${mesTexto(mes)}\nTiempo: ${tiempoTexto(r.tiempo)}\nCursos bíblicos: ${r.estudios}")
                                }, color = MoradoClaro)
                            }
                            HorizontalDivider(color = Superficie)
                        }
                        aviso()
                        boton("Volver", true) { volver() }
                        boton("Salir", true) { (ctx as? ComponentActivity)?.finish() }
                    }
                    Pantalla.OPCIONES -> {
                        val u = activo!!
                        titulo("Opciones de reinicio")
                        subtitulo(if (modoTemporal == "manual")
                            "Modo seleccionado: Manual (tú decides cuándo reiniciar)"
                            else "Modo seleccionado: Automático")
                        subtitulo("El total nunca se pierde: al reiniciar queda guardado en el historial mensual.")
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            boton("Automático", modifier = Modifier.weight(1f)) { modoTemporal = "automatico" }
                            boton("Manual", modifier = Modifier.weight(1f)) { modoTemporal = "manual" }
                        }
                        subtitulo("Día del mes en que se reinicia (solo modo automático)")
                        campo(dia, { dia = it.filter(Char::isDigit) }, "Día (1-31)", true)
                        aviso()
                        boton("Guardar") {
                            if (modoTemporal == "automatico" && ((dia.toIntOrNull() ?: 0) !in 1..31)) mensaje = "El día debe ser un número entre 1 y 31"
                            else {
                                u.modo = modoTemporal
                                if (modoTemporal == "automatico") u.diaReinicio = dia.toInt()
                                guardarActivo(); mensaje = "Configuración guardada"
                            }
                        }
                        boton("Reiniciar mes ahora", peligro = true) { dialogo = "reiniciar" }
                        boton("Volver", true) { volver() }
                        boton("Salir", true) { (ctx as? ComponentActivity)?.finish() }
                    }
                }
            }
        }
    }

    if (dialogo != null) {
        val d = dialogo!!
        val usuarioAEliminar = d.takeIf { it.startsWith("usuario:") }?.removePrefix("usuario:")
        val titulo = when (d) {
            "editar" -> "Editar registro"
            "borrar-registro" -> "Borrar registro"
            "reiniciar" -> "Reiniciar mes"
            else -> "Eliminar usuario"
        }
        AlertDialog(
            onDismissRequest = { dialogo = null },
            title = { Text(titulo) },
            text = {
                when (d) {
                    "editar" -> {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(editHoras, { editHoras = it.filter(Char::isDigit) }, label = { Text("Horas") })
                            OutlinedTextField(editMinutos, { editMinutos = it.filter(Char::isDigit) }, label = { Text("Minutos") })
                            if (errorEdicion.isNotBlank()) Text(errorEdicion, color = Rojo)
                            else if ((editMinutos.toIntOrNull() ?: 0) > 59) Text("Los minutos deben estar entre 0 y 59", color = Rojo)
                        }
                    }
                    "borrar-registro" -> Text("¿Eliminar este registro?")
                    "reiniciar" -> Text("¿Reiniciar ahora? El total actual quedará guardado en el historial mensual y empezarás un período nuevo en cero.")
                    else -> Text("¿Eliminar a ${usuarioAEliminar.orEmpty()}? Se perderá su historial.")
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    when (d) {
                        "editar" -> {
                            val h = editHoras.toIntOrNull()
                            val m = editMinutos.toIntOrNull()
                            if (h == null || m == null || m > 59) {
                                errorEdicion = if (m != null && m > 59) "Los minutos deben estar entre 0 y 59" else "Escribe solo números"
                            } else {
                                val anterior = activo!!.historial[seleccionado]
                                activo!!.historial[seleccionado] = anterior.copy(tiempo = "$h.${m.toString().padStart(2, '0')}")
                                guardarActivo()
                                dialogo = null
                            }
                        }
                        "borrar-registro" -> { activo!!.historial.removeAt(seleccionado); guardarActivo(); dialogo = null }
                        "reiniciar" -> { activo!!.reiniciar(); guardarActivo(); mensaje = "Mes reiniciado y guardado en el historial"; dialogo = null }
                        else -> {
                            val nombre = usuarioAEliminar.orEmpty()
                            repo.guardar(usuarios.filterNot { it.nombre == nombre })
                            refrescar()
                            dialogo = null
                        }
                    }
                }) {
                    Text(when (d) {
                        "borrar-registro" -> "Borrar"
                        "editar" -> "Guardar"
                        else -> if (usuarioAEliminar != null) "Eliminar" else "Confirmar"
                    })
                }
            },
            dismissButton = { TextButton(onClick = { dialogo = null }) { Text("Cancelar") } }
        )
    }
}
