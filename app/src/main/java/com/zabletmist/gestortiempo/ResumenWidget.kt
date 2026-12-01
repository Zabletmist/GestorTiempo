package com.zabletmist.gestortiempo

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.SystemClock
import android.view.View
import android.widget.RemoteViews
import android.util.Log
import com.zabletmist.gestortiempo.data.AjustesPrefs
import com.zabletmist.gestortiempo.data.AppDatabase
import com.zabletmist.gestortiempo.dominio.formatear
import com.zabletmist.gestortiempo.dominio.porcentajeMeta
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.time.YearMonth

/** Widget de pantalla de inicio: tiempo del mes, meta y botón del cronómetro. */
class ResumenWidget : AppWidgetProvider() {

    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        val pendiente = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                refrescarSeguro(context.applicationContext)
            } finally {
                pendiente.finish()
            }
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == ACCION_INICIAR) {
            val prefs = AjustesPrefs(context)
            if (prefs.inicioCronometro == null) prefs.inicioCronometro = System.currentTimeMillis()
            val pendiente = goAsync()
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    refrescarSeguro(context.applicationContext)
                } finally {
                    pendiente.finish()
                }
            }
        }
    }

    companion object {
        const val ACCION_INICIAR = "com.zabletmist.gestortiempo.INICIAR"

        /** Pide actualizar todos los widgets (se llama desde la app al cambiar datos). */
        fun actualizar(contexto: Context) {
            val app = contexto.applicationContext
            CoroutineScope(Dispatchers.IO).launch { refrescarSeguro(app) }
        }

        /** Un fallo del widget (por ejemplo, base de datos ocupada) no debe cerrar la app. */
        private suspend fun refrescarSeguro(app: Context) {
            try {
                refrescar(app)
            } catch (e: Exception) {
                Log.w("ResumenWidget", "No se pudo actualizar el widget", e)
            }
        }

        private suspend fun refrescar(app: Context) {
            val manager = AppWidgetManager.getInstance(app)
            val ids = manager.getAppWidgetIds(ComponentName(app, ResumenWidget::class.java))
            if (ids.isEmpty()) return

            val mes = YearMonth.now()
            val total = AppDatabase.obtener(app).dao().total(mes.atDay(1).toEpochDay(), mes.atEndOfMonth().toEpochDay())
            val prefs = AjustesPrefs(app)
            val meta = prefs.leer().metaHoras
            val inicio = prefs.inicioCronometro

            val vistas = RemoteViews(app.packageName, R.layout.widget_resumen)
            vistas.setTextViewText(R.id.w_total, formatear(total))
            vistas.setTextViewText(
                R.id.w_meta,
                if (meta > 0) "Meta: ${porcentajeMeta(total, meta)}% de $meta h" else "Tiempo del mes",
            )

            val abrirApp = PendingIntent.getActivity(
                app, 0, Intent(app, MainActivity::class.java),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            vistas.setOnClickPendingIntent(R.id.w_raiz, abrirApp)

            if (inicio != null) {
                vistas.setViewVisibility(R.id.w_crono, View.VISIBLE)
                vistas.setChronometer(
                    R.id.w_crono,
                    SystemClock.elapsedRealtime() - (System.currentTimeMillis() - inicio),
                    null,
                    true,
                )
                vistas.setTextViewText(R.id.w_boton, "Terminar y guardar")
                val terminar = Intent(app, MainActivity::class.java).apply {
                    putExtra(MainActivity.EXTRA_TERMINAR, true)
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
                }
                vistas.setOnClickPendingIntent(
                    R.id.w_boton,
                    PendingIntent.getActivity(app, 2, terminar, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE),
                )
            } else {
                vistas.setViewVisibility(R.id.w_crono, View.GONE)
                vistas.setTextViewText(R.id.w_boton, "Iniciar salida")
                val iniciar = Intent(app, ResumenWidget::class.java).setAction(ACCION_INICIAR)
                vistas.setOnClickPendingIntent(
                    R.id.w_boton,
                    PendingIntent.getBroadcast(app, 3, iniciar, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE),
                )
            }
            manager.updateAppWidget(ids, vistas)
        }
    }
}
