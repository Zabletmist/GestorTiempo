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
import com.zabletmist.gestortiempo.data.AppDatabase
import com.zabletmist.gestortiempo.ui.formatear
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
                refrescar(context.applicationContext)
            } finally {
                pendiente.finish()
            }
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == ACCION_INICIAR) {
            val prefs = context.getSharedPreferences("ajustes", Context.MODE_PRIVATE)
            if (prefs.getLong("inicio", 0L) == 0L) {
                prefs.edit().putLong("inicio", System.currentTimeMillis()).apply()
            }
            val pendiente = goAsync()
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    refrescar(context.applicationContext)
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
            CoroutineScope(Dispatchers.IO).launch { refrescar(app) }
        }

        private suspend fun refrescar(app: Context) {
            val manager = AppWidgetManager.getInstance(app)
            val ids = manager.getAppWidgetIds(ComponentName(app, ResumenWidget::class.java))
            if (ids.isEmpty()) return

            val mes = YearMonth.now()
            val total = AppDatabase.obtener(app).dao().total(mes.atDay(1).toEpochDay(), mes.atEndOfMonth().toEpochDay())
            val prefs = app.getSharedPreferences("ajustes", Context.MODE_PRIVATE)
            val meta = prefs.getInt("meta", 0)
            val inicio = prefs.getLong("inicio", 0L)

            val vistas = RemoteViews(app.packageName, R.layout.widget_resumen)
            vistas.setTextViewText(R.id.w_total, formatear(total))
            vistas.setTextViewText(
                R.id.w_meta,
                if (meta > 0) "Meta: ${(total * 100L / (meta * 60L)).coerceAtMost(999)}% de $meta h" else "Tiempo del mes",
            )

            val abrirApp = PendingIntent.getActivity(
                app, 0, Intent(app, MainActivity::class.java),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            vistas.setOnClickPendingIntent(R.id.w_raiz, abrirApp)

            if (inicio > 0) {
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
