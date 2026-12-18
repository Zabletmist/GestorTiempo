package com.zabletmist.gestortiempo.ui

import com.zabletmist.gestortiempo.dominio.*
import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.zabletmist.gestortiempo.data.Respaldo
import com.zabletmist.gestortiempo.data.RespaldoCifrado
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun HojaAjustes(
    ajustes: Ajustes,
    vm: MainViewModel,
    onAviso: (String) -> Unit,
    onCerrar: () -> Unit,
) {
    val contexto = LocalContext.current
    val scope = rememberCoroutineScope()
    var nombre by remember { mutableStateOf(ajustes.nombre) }
    var pendiente by remember { mutableStateOf<Respaldo.Datos?>(null) }
    var mostrarExportar by remember { mutableStateOf(false) }
    var cifrarExportacion by remember { mutableStateOf(true) }
    var contrasenaExportar by remember { mutableStateOf("") }
    var confirmarExportar by remember { mutableStateOf("") }
    var claveExportacionPendiente by remember { mutableStateOf<CharArray?>(null) }
    var exportacionCifradaPendiente by remember { mutableStateOf(true) }
    var archivoCifradoPendiente by remember { mutableStateOf<ByteArray?>(null) }
    var pedirClaveImportacion by remember { mutableStateOf(false) }
    var contrasenaImportar by remember { mutableStateOf("") }
    var panel by remember { mutableStateOf(0) } // 0 = ninguno, 1 = Acerca de, 2 = Consejos

    val lanzadorPermiso = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
        if (ok) vm.ponerRecordatorio(true)
        else onAviso("Sin permiso de notificaciones no puedo recordarte")
    }

    val lanzadorExportar = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/octet-stream"),
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val ok = try {
                    val texto = vm.exportar()
                    val archivo = if (exportacionCifradaPendiente) {
                        RespaldoCifrado.cifrar(texto, checkNotNull(claveExportacionPendiente) { "Falta la contraseña del respaldo" })
                    } else {
                        texto.toByteArray(Charsets.UTF_8)
                    }
                    withContext(Dispatchers.IO) {
                        contexto.contentResolver.openOutputStream(uri)?.use { it.write(archivo) }
                            ?: throw IllegalStateException("No se pudo abrir el destino")
                    }
                    true
                } catch (e: Exception) {
                    false
                } finally {
                    claveExportacionPendiente?.fill('\u0000')
                    claveExportacionPendiente = null
                    exportacionCifradaPendiente = true
                }
                onAviso(if (ok) "Respaldo guardado" else "No se pudo guardar el respaldo")
            }
        } else {
            claveExportacionPendiente?.fill('\u0000')
            claveExportacionPendiente = null
            exportacionCifradaPendiente = true
        }
    }

    val lanzadorImportar = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            scope.launch {
                val archivo = try {
                    withContext(Dispatchers.IO) {
                        contexto.contentResolver.openInputStream(uri)?.use { leerBytesLimitado(it) }
                    }
                } catch (e: Exception) {
                    null
                }
                when {
                    archivo == null -> onAviso("No se pudo leer el archivo (o es demasiado grande)")
                    RespaldoCifrado.esCifrado(archivo) -> {
                        archivoCifradoPendiente = archivo
                        pedirClaveImportacion = true
                    }
                    else -> procesarTextoImportado(archivo.decodeToString(), { pendiente = it }, onAviso)
                }
            }
        }
    }

    fun alternarRecordatorio(activar: Boolean) {
        val necesitaPermiso = activar && Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(contexto, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        if (necesitaPermiso) lanzadorPermiso.launch(Manifest.permission.POST_NOTIFICATIONS)
        else vm.ponerRecordatorio(activar)
    }

    ModalBottomSheet(
        onDismissRequest = onCerrar,
        containerColor = P.superficie,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 24.dp)
                .padding(bottom = 24.dp),
        ) {
            Text("Opciones", style = MaterialTheme.typography.headlineMedium)
            Spacer(Modifier.height(20.dp))

            Etiqueta("Tu nombre")
            OutlinedTextField(
                value = nombre,
                onValueChange = { nombre = it.take(Limites.NOMBRE_USUARIO_MAX); vm.guardarNombre(nombre) },
                singleLine = true,
                textStyle = MaterialTheme.typography.bodyLarge,
                placeholder = { Text("Sale en el resumen", style = MaterialTheme.typography.bodyLarge) },
                modifier = Modifier.fillMaxWidth(),
            )

            Spacer(Modifier.height(24.dp))
            Etiqueta("Tamaño de letra")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("Normal", "Grande", "Muy grande").forEachIndexed { i, texto ->
                    ChipOpcion(texto, ajustes.tamano == i) { vm.ponerTamano(i) }
                }
            }
            Text(
                "Se suma al tamaño de letra de tu teléfono.",
                color = P.tenue,
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(top = 4.dp),
            )

            Spacer(Modifier.height(24.dp))
            Etiqueta("Apariencia")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("Oscuro", "Claro", "Del sistema").forEachIndexed { i, texto ->
                    ChipOpcion(texto, ajustes.tema == i) { vm.ponerTema(i) }
                }
            }
            Text(
                "«Claro» tiene más contraste: letras negras sobre fondo blanco.",
                color = P.tenue,
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(top = 4.dp),
            )

            Spacer(Modifier.height(24.dp))
            Etiqueta("Año en Progreso")
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                ChipOpcion("Sept. a agosto", !ajustes.anioEnero) { vm.ponerAnioEnero(false) }
                ChipOpcion("Enero a diciembre", ajustes.anioEnero) { vm.ponerAnioEnero(true) }
            }
            Text(
                "Cómo se agrupan los meses en la pestaña Progreso. Tus datos no cambian.",
                color = P.tenue,
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(top = 4.dp),
            )

            Spacer(Modifier.height(24.dp))
            Etiqueta("Meta de horas al mes")
            FilaAjuste(
                etiqueta = "Horas",
                valor = if (ajustes.metaHoras == 0) "—" else "${ajustes.metaHoras}",
                onMenos = { vm.cambiarMeta(ajustes.metaHoras - Limites.PASO_META_HORAS) },
                onMas = { vm.cambiarMeta(ajustes.metaHoras + Limites.PASO_META_HORAS) },
            )
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ChipAccion("30 h") { vm.cambiarMeta(30) }
                ChipAccion("50 h") { vm.cambiarMeta(50) }
                ChipAccion("Sin meta") { vm.cambiarMeta(0) }
            }

            Spacer(Modifier.height(24.dp))
            Etiqueta("Días en que sales a predicar")
            val nombresDias = listOf("Lun", "Mar", "Mié", "Jue", "Vie", "Sáb", "Dom")
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                nombresDias.forEachIndexed { i, texto ->
                    val dia = i + 1
                    ChipOpcion(texto, dia in ajustes.dias) { vm.alternarDia(dia) }
                }
            }
            Text(
                "Con tus días calculo cuántas salidas te quedan y cuánto tiempo necesitas en cada una.",
                color = P.tenue,
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(top = 8.dp),
            )

            Spacer(Modifier.height(24.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Recordatorio de informe", style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold)
                    Text(
                        "Aviso el último día del mes, a las 8:00 p. m.",
                        color = P.tenue,
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
                Switch(
                    checked = ajustes.recordatorio,
                    onCheckedChange = ::alternarRecordatorio,
                    colors = SwitchDefaults.colors(checkedTrackColor = P.morado, checkedThumbColor = Color.White),
                )
            }

            Spacer(Modifier.height(24.dp))
            Etiqueta("Respaldo de datos")
            Text(
                "Guarda tus datos para recuperarlos si cambias de teléfono. El cifrado con contraseña está activado por defecto; también puedes exportar sin cifrar.",
                color = P.tenue,
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(bottom = 10.dp),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(
                    onClick = { cifrarExportacion = true; mostrarExportar = true },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f),
                ) { Text("Exportar", fontSize = 18.sp, fontWeight = FontWeight.SemiBold, color = P.acento) }
                OutlinedButton(
                    onClick = { lanzadorImportar.launch(arrayOf("text/plain", "*/*")) },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f),
                ) { Text("Importar", fontSize = 18.sp, fontWeight = FontWeight.SemiBold, color = P.acento) }
            }

            Spacer(Modifier.height(16.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(
                    onClick = { panel = 1 },
                    shape = RoundedCornerShape(14.dp),
                ) { Text("Acerca de", fontSize = 18.sp, fontWeight = FontWeight.SemiBold, color = P.acento) }
                OutlinedButton(
                    onClick = { panel = 2 },
                    shape = RoundedCornerShape(14.dp),
                ) { Text("Consejos", fontSize = 18.sp, fontWeight = FontWeight.SemiBold, color = P.acento) }
            }

            Spacer(Modifier.height(28.dp))
            Button(
                onClick = onCerrar,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth().height(60.dp),
                colors = ButtonDefaults.buttonColors(containerColor = P.morado, contentColor = Color.White),
            ) { Text("Listo", fontWeight = FontWeight.Bold, fontSize = 20.sp) }
        }
    }

    when (panel) {
        1 -> HojaAcerca(onCerrar = { panel = 0 })
        2 -> HojaConsejos(onCerrar = { panel = 0 })
    }

    if (mostrarExportar) {
        AlertDialog(
            onDismissRequest = {
                mostrarExportar = false
                cifrarExportacion = true
                contrasenaExportar = ""
                confirmarExportar = ""
            },
            containerColor = P.superficie,
            title = { Text("Exportar respaldo", style = MaterialTheme.typography.titleMedium) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Cifrar con contraseña", modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
                        Switch(checked = cifrarExportacion, onCheckedChange = {
                            cifrarExportacion = it
                            if (!it) { contrasenaExportar = ""; confirmarExportar = "" }
                        })
                    }
                    if (cifrarExportacion) {
                        OutlinedTextField(
                            value = contrasenaExportar,
                            onValueChange = { contrasenaExportar = it },
                            label = { Text("Contraseña") },
                            singleLine = true,
                            visualTransformation = androidx.compose.ui.text.input.PasswordVisualTransformation(),
                            modifier = Modifier.fillMaxWidth(),
                        )
                        OutlinedTextField(
                            value = confirmarExportar,
                            onValueChange = { confirmarExportar = it },
                            label = { Text("Confirmar contraseña") },
                            singleLine = true,
                            visualTransformation = androidx.compose.ui.text.input.PasswordVisualTransformation(),
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Text("Usa al menos ${RespaldoCifrado.LONGITUD_MINIMA_CONTRASENA} caracteres. Si la pierdes, no podrás recuperar el respaldo.", color = P.tenue, style = MaterialTheme.typography.bodySmall)
                    } else {
                        Text("El archivo no estará cifrado. Cualquier persona que pueda abrirlo podrá leer nombres, direcciones y notas.", color = P.peligro, style = MaterialTheme.typography.bodySmall)
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val clave = if (cifrarExportacion) contrasenaExportar.toCharArray() else null
                    claveExportacionPendiente = clave
                    exportacionCifradaPendiente = cifrarExportacion
                    mostrarExportar = false
                    cifrarExportacion = true
                    contrasenaExportar = ""
                    confirmarExportar = ""
                    val nombreArchivo = if (clave != null) "gestor-tiempo-${LocalDate.now()}.gtbackup" else "gestor-tiempo-${LocalDate.now()}.txt"
                    lanzadorExportar.launch(nombreArchivo)
                }, enabled = !cifrarExportacion || (contrasenaExportar.length >= RespaldoCifrado.LONGITUD_MINIMA_CONTRASENA && contrasenaExportar == confirmarExportar)) {
                    Text("Exportar respaldo", color = P.acento)
                }
            },
            dismissButton = {
                TextButton(onClick = { mostrarExportar = false; cifrarExportacion = true; contrasenaExportar = ""; confirmarExportar = "" }) { Text("Cancelar", color = P.tenue) }
            },
        )
    }

    if (pedirClaveImportacion) {
        AlertDialog(
            onDismissRequest = { pedirClaveImportacion = false; contrasenaImportar = ""; archivoCifradoPendiente = null },
            containerColor = P.superficie,
            title = { Text("Desbloquear respaldo", style = MaterialTheme.typography.titleMedium) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Este archivo está cifrado. Introduce la contraseña usada al exportarlo.")
                    OutlinedTextField(
                        value = contrasenaImportar,
                        onValueChange = { contrasenaImportar = it },
                        label = { Text("Contraseña") },
                        singleLine = true,
                        visualTransformation = androidx.compose.ui.text.input.PasswordVisualTransformation(),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val clave = contrasenaImportar.toCharArray()
                    val archivo = archivoCifradoPendiente
                    pedirClaveImportacion = false
                    contrasenaImportar = ""
                    archivoCifradoPendiente = null
                    scope.launch {
                        val texto = try {
                            withContext(Dispatchers.Default) { RespaldoCifrado.descifrar(checkNotNull(archivo), clave) }
                        } catch (e: Exception) { null }
                        finally {
                            clave.fill('\u0000')
                            archivo?.fill(0)
                        }
                        if (texto == null) onAviso("Contraseña incorrecta o respaldo dañado")
                        else procesarTextoImportado(texto, { pendiente = it }, onAviso)
                    }
                }, enabled = contrasenaImportar.isNotEmpty()) { Text("Continuar", color = P.acento) }
            },
            dismissButton = {
                TextButton(onClick = { pedirClaveImportacion = false; contrasenaImportar = ""; archivoCifradoPendiente = null }) { Text("Cancelar", color = P.tenue) }
            },
        )
    }

    pendiente?.let { datos ->
        AlertDialog(
            onDismissRequest = { pendiente = null },
            containerColor = P.superficie,
            title = { Text("¿Importar respaldo?", style = MaterialTheme.typography.titleMedium) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Se reemplazarán TODOS los datos actuales por:",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    Text(
                        "• ${datos.registros.size} registros de tiempo\n" +
                            "• ${datos.cursos.size} meses con cursos bíblicos\n" +
                            "• ${datos.revisitas.size} revisitas\n" +
                            "• ${datos.visitas.size} visitas en el historial",
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.SemiBold,
                    )
                    if (datos.invalidas > 0) {
                        Text(
                            "Se ignorarán ${datos.invalidas} líneas dañadas o con valores imposibles.",
                            color = P.peligro,
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    pendiente = null
                    scope.launch {
                        val ok = try { vm.importar(datos) } catch (e: Exception) { false }
                        if (ok) {
                            nombre = vm.estado.value.ajustes.nombre
                            onAviso("Respaldo importado")
                        } else {
                            onAviso("No se pudo importar; tus datos no cambiaron")
                        }
                    }
                }) { Text("Importar", color = P.peligro, fontSize = 18.sp) }
            },
            dismissButton = {
                TextButton(onClick = { pendiente = null }) { Text("Cancelar", color = P.tenue, fontSize = 18.sp) }
            },
        )
    }
}

private fun procesarTextoImportado(texto: String, alConfirmar: (Respaldo.Datos) -> Unit, onAviso: (String) -> Unit) {
    val datos = Respaldo.leer(texto)
    when {
        datos == null -> onAviso("Ese archivo no es un respaldo de esta app")
        datos.total == 0 -> onAviso("El respaldo no tiene datos válidos; no se cambió nada")
        else -> alConfirmar(datos)
    }
}

/** Lee un archivo binario dentro del límite del formato más la cabecera y etiqueta GCM. */
private fun leerBytesLimitado(entrada: java.io.InputStream): ByteArray? {
    val salida = java.io.ByteArrayOutputStream()
    val bloque = ByteArray(8192)
    var total = 0
    val maximo = Respaldo.LIMITE_TEXTO + 128
    while (true) {
        val n = entrada.read(bloque)
        if (n < 0) break
        total += n
        if (total > maximo) return null
        salida.write(bloque, 0, n)
    }
    return salida.toByteArray()
}
