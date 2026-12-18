package com.zabletmist.gestortiempo.ui

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private const val NOMBRE_APP = "Mi Predicación"
private const val CREADOR = "Zabletmist"
private const val CORREO = "zabletmistxvirtual@gmail.com"
private const val REPOSITORIO = "https://github.com/Zabletmist/GestorTiempo"

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun HojaAcerca(onCerrar: () -> Unit) {
    val contexto = LocalContext.current
    val version = remember {
        try {
            contexto.packageManager.getPackageInfo(contexto.packageName, 0).versionName ?: ""
        } catch (e: Exception) {
            ""
        }
    }

    fun abrir(intento: Intent) {
        try {
            contexto.startActivity(intento)
        } catch (e: Exception) {
            Toast.makeText(contexto, "No se encontró una app para abrir esto", Toast.LENGTH_SHORT).show()
        }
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
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text("Acerca de", style = MaterialTheme.typography.headlineMedium)
            Column {
                Text(NOMBRE_APP, style = MaterialTheme.typography.titleMedium, color = P.acento)
                if (version.isNotEmpty()) {
                    Text("Versión $version", color = P.tenue, style = MaterialTheme.typography.bodySmall)
                }
            }
            Text(
                "Sirve para llevar tu tiempo de predicación, tus cursos bíblicos y tus revisitas, " +
                    "y para ver cómo vas con tu meta.",
                style = MaterialTheme.typography.bodyLarge,
            )
            Text(
                "Todo se guarda en tu teléfono. La app no usa internet ni cuentas y desactiva las copias automáticas de Android. " +
                    "Puedes crear un respaldo manual desde Opciones; el cifrado con contraseña está activado por defecto.",
                style = MaterialTheme.typography.bodyMedium,
                color = P.tenue,
            )

            Spacer(Modifier.height(4.dp))
            Text("Creador", style = MaterialTheme.typography.titleMedium, color = P.acento)
            Text("Hecha por $CREADOR.", style = MaterialTheme.typography.bodyLarge)
            Text(
                "¿Un comentario, una idea o algo que no funciona? Escríbeme: $CORREO",
                style = MaterialTheme.typography.bodyMedium,
                color = P.tenue,
            )

            Button(
                onClick = {
                    abrir(
                        Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:")).apply {
                            putExtra(Intent.EXTRA_EMAIL, arrayOf(CORREO))
                            putExtra(Intent.EXTRA_SUBJECT, "Comentario sobre $NOMBRE_APP $version".trim())
                            putExtra(
                                Intent.EXTRA_TEXT,
                                "\n\n—\nVersión $version · Android ${Build.VERSION.RELEASE}",
                            )
                        },
                    )
                },
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth().height(60.dp),
                colors = ButtonDefaults.buttonColors(containerColor = P.morado, contentColor = Color.White),
            ) { Text("Enviar comentario", fontWeight = FontWeight.Bold, fontSize = 20.sp) }

            OutlinedButton(
                onClick = { abrir(Intent(Intent.ACTION_VIEW, Uri.parse(REPOSITORIO))) },
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth().height(56.dp),
            ) { Text("Ver el código en GitHub", fontSize = 18.sp, fontWeight = FontWeight.SemiBold, color = P.acento) }
        }
    }
}

private val CONSEJOS = listOf(
    "Cronómetro" to "Toca «Iniciar salida» al salir y «Terminar y guardar» al volver. El tiempo sigue contando aunque cierres la app.",
    "Si olvidaste el cronómetro" to "Usa «Agregar tiempo» para anotarlo a mano, con su fecha.",
    "Meta y días de salida" to "En Opciones puedes poner tu meta de horas y tus días de salida. Con eso la app calcula cuánto necesitas en cada salida.",
    "Revisitas" to "Después de visitar a alguien toca «Visité hoy» y elige la próxima fecha. La insignia en Revisitas cuenta las que tienes pendientes.",
    "Resumen del mes" to "Desde la tarjeta del total puedes copiar o compartir tu resumen para enviarlo.",
    "Si borras algo por error" to "Toca «Deshacer» en el aviso que aparece abajo.",
    "Respaldo" to "Exporta un respaldo de vez en cuando. El cifrado con contraseña está activado por defecto. Si cambias de teléfono, importa el archivo para recuperar tus datos. Guárdalo en un lugar privado y no pierdas la contraseña.",
    "Widget" to "Puedes poner el widget en tu pantalla de inicio para ver tu resumen sin abrir la app.",
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun HojaConsejos(onCerrar: () -> Unit) {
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
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text("Consejos", style = MaterialTheme.typography.headlineMedium)
            CONSEJOS.forEach { (titulo, texto) ->
                Column {
                    Text(titulo, style = MaterialTheme.typography.titleMedium, color = P.acento)
                    Text(texto, style = MaterialTheme.typography.bodyLarge)
                }
            }
        }
    }
}
