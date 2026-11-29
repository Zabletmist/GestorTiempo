package com.zabletmist.gestortiempo

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import java.time.Instant
import java.time.YearMonth
import java.time.ZoneId

/** Recordatorio de fin de mes: el último día de cada mes a las 8:00 p. m. */
object Recordatorio {
    private const val CANAL = "informe"

    private fun proximo(): Long {
        val zona = ZoneId.systemDefault()
        val limite = Instant.now().plusSeconds(60)
        var mes = YearMonth.now()
        var momento = mes.atEndOfMonth().atTime(20, 0).atZone(zona)
        if (momento.toInstant().isBefore(limite)) {
            mes = mes.plusMonths(1)
            momento = mes.atEndOfMonth().atTime(20, 0).atZone(zona)
        }
        return momento.toInstant().toEpochMilli()
    }

    private fun pendiente(c: Context): PendingIntent = PendingIntent.getBroadcast(
        c, 1, Intent(c, AlarmaReceiver::class.java),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    fun programar(c: Context) {
        val am = c.getSystemService(AlarmManager::class.java)
        am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, proximo(), pendiente(c))
    }

    fun cancelar(c: Context) {
        c.getSystemService(AlarmManager::class.java).cancel(pendiente(c))
    }

    fun activado(c: Context): Boolean =
        c.getSharedPreferences("ajustes", Context.MODE_PRIVATE).getBoolean("recordatorio", false)

    fun mostrarNotificacion(c: Context) {
        val nm = c.getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(
            NotificationChannel(CANAL, "Informe mensual", NotificationManager.IMPORTANCE_DEFAULT),
        )
        val abrir = PendingIntent.getActivity(
            c, 0, Intent(c, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE,
        )
        val n = NotificationCompat.Builder(c, CANAL)
            .setSmallIcon(R.drawable.ic_notif)
            .setContentTitle("Hoy termina el mes")
            .setContentText("Revisa tu tiempo y envía tu informe de predicación.")
            .setContentIntent(abrir)
            .setAutoCancel(true)
            .build()
        nm.notify(1, n)
    }
}

class AlarmaReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (!Recordatorio.activado(context)) return
        Recordatorio.mostrarNotificacion(context)
        Recordatorio.programar(context)
    }
}

class ArranqueReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED && Recordatorio.activado(context)) {
            Recordatorio.programar(context)
        }
    }
}
