package com.sleepeasy.app.routine

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.sleepeasy.app.MainActivity
import com.sleepeasy.app.R
import com.sleepeasy.app.data.Store
import java.time.LocalDateTime
import java.time.ZoneId

object Reminders {
    private const val CHANNEL = "winddown"

    fun schedule(context: Context) {
        val store = Store(context)
        val am = context.getSystemService(AlarmManager::class.java)
        val pi = pendingIntent(context)
        am.cancel(pi)
        if (!store.windDownOn) return

        val now = LocalDateTime.now()
        var next = now.toLocalDate().atTime(store.windDownAt / 60, store.windDownAt % 60)
        if (!next.isAfter(now.plusMinutes(1))) next = next.plusDays(1)
        val at = next.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        // Inexact is fine for a gentle reminder and needs no special permission.
        am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi)
    }

    private fun pendingIntent(context: Context): PendingIntent =
        PendingIntent.getBroadcast(
            context, 10, Intent(context, WindDownReceiver::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

    @android.annotation.SuppressLint("MissingPermission")
    fun notify(context: Context) {
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS)
            != PackageManager.PERMISSION_GRANTED
        ) return
        val nm = context.getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(
            NotificationChannel(CHANNEL, "Wind-down reminder", NotificationManager.IMPORTANCE_DEFAULT)
        )
        val open = PendingIntent.getActivity(
            context, 11, Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val n = NotificationCompat.Builder(context, CHANNEL)
            .setSmallIcon(R.drawable.ic_moon)
            .setContentTitle("Time to wind down")
            .setContentText("Dim the lights. Screens away soon. Do a brain dump if your head is busy.")
            .setStyle(NotificationCompat.BigTextStyle().bigText(
                "Dim the lights. Screens away soon. Do a brain dump if your head is busy."
            ))
            .setContentIntent(open)
            .setAutoCancel(true)
            .setColor(0xFF7A2E27.toInt())
            .build()
        NotificationManagerCompat.from(context).notify(2, n)
    }
}

class WindDownReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        Reminders.notify(context)
        Reminders.schedule(context) // next day
    }
}

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED) Reminders.schedule(context)
    }
}
