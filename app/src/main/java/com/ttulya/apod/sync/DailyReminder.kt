package com.ttulya.apod.sync

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import java.time.Duration
import java.time.ZonedDateTime
import java.util.concurrent.TimeUnit

object DailyReminder {
    private const val NAME = "atlas-daily-reminder"
    fun schedule(context: Context, enabled: Boolean, minute: Int) {
        val manager = WorkManager.getInstance(context)
        if (!enabled) { manager.cancelUniqueWork(NAME); return }
        val now = ZonedDateTime.now()
        var next = now.toLocalDate().atStartOfDay(now.zone).plusMinutes(minute.coerceIn(0, 1439).toLong())
        if (!next.isAfter(now)) next = next.plusDays(1)
        val delay = Duration.between(now, next).toMillis().coerceAtLeast(0)
        val work = PeriodicWorkRequestBuilder<DailyReminderWorker>(24, TimeUnit.HOURS)
            .setInitialDelay(delay, TimeUnit.MILLISECONDS).build()
        manager.enqueueUniquePeriodicWork(NAME, ExistingPeriodicWorkPolicy.CANCEL_AND_REENQUEUE, work)
    }
}

class DailyReminderWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val prefs = applicationContext.getSharedPreferences("atlas_settings", Context.MODE_PRIVATE)
        if (prefs.getBoolean("daily_enabled", false)) AppNotifier(applicationContext).showDailyReminder()
        return Result.success()
    }
}
