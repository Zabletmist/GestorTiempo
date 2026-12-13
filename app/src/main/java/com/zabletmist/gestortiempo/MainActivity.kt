package com.zabletmist.gestortiempo

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.zabletmist.gestortiempo.ui.ESCALAS
import com.zabletmist.gestortiempo.ui.MainViewModel
import com.zabletmist.gestortiempo.ui.PantallaPrincipal
import com.zabletmist.gestortiempo.ui.TemaGestor

class MainActivity : ComponentActivity() {
    private val viewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        procesar(intent)
        setContent {
            // Solo se observa la apariencia: un cambio en los registros, cursos o revisitas no recompone la raíz.
            val a by viewModel.apariencia.collectAsStateWithLifecycle()
            val oscuro = when (a.tema) {
                1 -> false
                2 -> isSystemInDarkTheme()
                else -> true
            }
            DisposableEffect(oscuro) {
                val estilo = if (oscuro) {
                    SystemBarStyle.dark(Color.TRANSPARENT)
                } else {
                    SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                }
                enableEdgeToEdge(statusBarStyle = estilo, navigationBarStyle = estilo)
                onDispose { }
            }
            TemaGestor(oscuro = oscuro, escala = ESCALAS[a.tamano]) {
                PantallaPrincipal(viewModel)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        procesar(intent)
    }

    override fun onResume() {
        super.onResume()
        // El widget pudo iniciar o cambiar el cronómetro mientras la app estaba en segundo plano.
        viewModel.alReanudar()
    }

    private fun procesar(intent: Intent?) {
        if (intent?.getBooleanExtra(EXTRA_TERMINAR, false) == true) {
            intent.removeExtra(EXTRA_TERMINAR)
            viewModel.solicitarTerminar()
        }
    }

    companion object {
        const val EXTRA_TERMINAR = "terminar"
    }
}
