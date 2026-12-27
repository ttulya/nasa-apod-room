package com.ttulya.apod.sync

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import com.ttulya.apod.MainActivity

internal class AppNotifier(private val context: Context) {
    private val manager = context.getSystemService(NotificationManager::class.java)
    private val preferences = context.getSharedPreferences("notification_state", Context.MODE_PRIVATE)

    fun showDailyReminder() {
        if (!isAllowed()) return
        createChannels()
        val kk = context.getSharedPreferences("atlas_settings", Context.MODE_PRIVATE).getString("language", "ru") == "kk"
        val notification = Notification.Builder(context, APOD_CHANNEL)
            .setSmallIcon(android.R.drawable.ic_menu_gallery)
            .setContentTitle(if (kk) "Аспан атласы" else "Атлас неба")
            .setContentText(if (kk) "Бүгінгі NASA суретін көріңіз" else "Посмотрите сегодняшний снимок NASA")
            .setContentIntent(openAppIntent()).setAutoCancel(true).build()
        try { manager.notify(1002, notification) } catch (_: SecurityException) { }
    }

    fun showNewApod(date: String, title: String): Boolean = synchronized(this) {
        if (!context.getSharedPreferences("atlas_settings", Context.MODE_PRIVATE).getBoolean("new_photos", true)) return false
        if (preferences.getString("last_apod_date", null) == date || !isAllowed()) return false
        createChannels()
        val notification = Notification.Builder(context, APOD_CHANNEL)
            .setSmallIcon(android.R.drawable.ic_menu_gallery)
            .setContentTitle("Новый снимок NASA")
            .setContentText(title)
            .setStyle(Notification.BigTextStyle().bigText(title))
            .setContentIntent(openAppIntent())
            .setAutoCancel(true)
            .build()
        try {
            manager.notify(APOD_NOTIFICATION_ID, notification)
            preferences.edit().putString("last_apod_date", date).apply()
            true
        } catch (_: SecurityException) {
            false
        }
    }

    fun showEventReminder(key: String, title: String, date: String): Boolean = synchronized(this) {
        if (!context.getSharedPreferences("atlas_settings", Context.MODE_PRIVATE).getBoolean("event_notifications", true)) return false
        if (preferences.getString("last_event_$key", null) == date || !isAllowed()) return false
        createChannels()
        val notification = Notification.Builder(context, EVENT_CHANNEL)
            .setSmallIcon(android.R.drawable.ic_menu_my_calendar)
            .setContentTitle("Скоро астрономическое событие")
            .setContentText("$title · $date (Астана)")
            .setStyle(Notification.BigTextStyle().bigText("$title · $date (Астана)"))
            .setContentIntent(openAppIntent())
            .setAutoCancel(true)
            .build()
        try {
            manager.notify(key.hashCode() and Int.MAX_VALUE, notification)
            preferences.edit().putString("last_event_$key", date).apply()
            true
        } catch (_: SecurityException) {
            false
        }
    }

    fun createChannels() {
        manager.createNotificationChannel(
            NotificationChannel(APOD_CHANNEL, "Фотография NASA", NotificationManager.IMPORTANCE_DEFAULT)
        )
        manager.createNotificationChannel(
            NotificationChannel(EVENT_CHANNEL, "События неба", NotificationManager.IMPORTANCE_DEFAULT)
        )
    }

    private fun isAllowed(): Boolean = Build.VERSION.SDK_INT < 33 ||
        context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED

    private fun openAppIntent(): PendingIntent = PendingIntent.getActivity(
        context, 0,
        Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )

    private companion object {
        const val APOD_CHANNEL = "apod_daily"
        const val EVENT_CHANNEL = "sky_events"
        const val APOD_NOTIFICATION_ID = 1001
    }
}
