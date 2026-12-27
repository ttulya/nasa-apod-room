package com.ttulya.apod

import android.Manifest
import android.app.AlertDialog
import android.content.pm.PackageManager
import android.os.Bundle
import android.os.Build
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import com.ttulya.apod.events.EventCatalog
import com.ttulya.apod.sync.AppNotifier
import com.ttulya.apod.sync.DailyApodScheduler
import com.ttulya.apod.sync.EventReminderScheduler
import com.ttulya.apod.ui.ApodApp
import com.ttulya.apod.ui.theme.ApodTheme
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val notificationPermission = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { /* WorkManager will notify after the next new APOD or event. */ }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        DailyApodScheduler.schedule(applicationContext)
        AppNotifier(applicationContext).createChannels()
        setContent {
            ApodTheme {
                ApodApp()
            }
        }
        scheduleUpcomingReminders()
        explainNotificationPermission()
    }

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }

    private fun scheduleUpcomingReminders() {
        scope.launch {
            runCatching { EventCatalog.upcoming(applicationContext) }
                .onSuccess { EventReminderScheduler.schedule(applicationContext, it) }
        }
    }

    private fun explainNotificationPermission() {
        if (Build.VERSION.SDK_INT < 33 ||
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
        ) return
        val preferences = getSharedPreferences("notification_state", MODE_PRIVATE)
        if (preferences.getBoolean("permission_requested", false)) return
        if (preferences.getLong("permission_deferred_until", 0) > System.currentTimeMillis()) return
        AlertDialog.Builder(this)
            .setTitle("Напоминания о космосе")
            .setMessage("Разрешите уведомления, чтобы получать новый снимок NASA и напоминания о событиях неба.")
            .setPositiveButton("Разрешить") { _, _ ->
                preferences.edit().putBoolean("permission_requested", true).apply()
                notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
            .setNegativeButton("Позже") { _, _ ->
                preferences.edit().putLong(
                    "permission_deferred_until", System.currentTimeMillis() + 7L * 24 * 60 * 60 * 1000
                ).apply()
            }
            .show()
    }
}
