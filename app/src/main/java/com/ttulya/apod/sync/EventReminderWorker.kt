package com.ttulya.apod.sync

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import java.time.Instant

class EventReminderWorker(context: Context, parameters: WorkerParameters) :
    CoroutineWorker(context, parameters) {

    override suspend fun doWork(): Result {
        val key = inputData.getString(KEY) ?: return Result.failure()
        val title = inputData.getString(TITLE) ?: return Result.failure()
        val date = inputData.getString(DATE) ?: return Result.failure()
        val expiresAt = inputData.getLong(EXPIRES_AT, 0)
        if (expiresAt <= Instant.now().toEpochMilli()) return Result.success()
        AppNotifier(applicationContext).showEventReminder(key, title, date)
        return Result.success()
    }

    companion object {
        const val KEY = "event_key"
        const val TITLE = "event_title"
        const val DATE = "event_date"
        const val EXPIRES_AT = "event_expires_at"
    }
}
