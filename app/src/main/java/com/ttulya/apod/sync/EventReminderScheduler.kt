package com.ttulya.apod.sync

import android.content.Context
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.workDataOf
import com.ttulya.apod.events.AstronomyEvent
import java.time.Duration
import java.time.Instant
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import java.util.concurrent.TimeUnit

object EventReminderScheduler {
    fun schedule(context: Context, events: List<AstronomyEvent>, now: Instant = Instant.now()) {
        val workManager = WorkManager.getInstance(context.applicationContext)
        events.forEach { event ->
            val expiresAt = ReminderTiming.expiresAt(event.time, event.hasExactTime)
            if (!expiresAt.isAfter(now)) return@forEach
            val reminderAt = ReminderTiming.reminderAt(event.time, event.hasExactTime)
            val delayMillis = Duration.between(now, reminderAt).toMillis().coerceAtLeast(0)
            val date = event.time.withZoneSameInstant(ReminderTiming.ASTANA).format(DATE_FORMAT)
            val key = event.id
            val request = OneTimeWorkRequestBuilder<EventReminderWorker>()
                .setInitialDelay(delayMillis, TimeUnit.MILLISECONDS)
                .setInputData(workDataOf(
                    EventReminderWorker.KEY to key,
                    EventReminderWorker.TITLE to event.title,
                    EventReminderWorker.DATE to date,
                    EventReminderWorker.EXPIRES_AT to expiresAt.toEpochMilli()
                ))
                .build()
            workManager.enqueueUniqueWork("sky-reminder:$key", ExistingWorkPolicy.REPLACE, request)
        }
    }

    private val DATE_FORMAT = DateTimeFormatter.ofPattern("d MMMM yyyy", Locale.forLanguageTag("ru"))
}

/** WorkManager is inexact; these instants are requested times, not alarm guarantees. */
internal object ReminderTiming {
    val ASTANA: ZoneId = ZoneId.of("Asia/Almaty")

    fun reminderAt(eventTime: ZonedDateTime, hasExactTime: Boolean): Instant =
        if (hasExactTime) {
            eventTime.toInstant().minus(Duration.ofDays(1))
        } else {
            eventTime.withZoneSameInstant(ASTANA).toLocalDate().minusDays(1)
                .atTime(18, 0).atZone(ASTANA).toInstant()
        }

    fun expiresAt(eventTime: ZonedDateTime, hasExactTime: Boolean): Instant =
        if (hasExactTime) {
            eventTime.toInstant()
        } else {
            eventTime.withZoneSameInstant(ASTANA).toLocalDate().plusDays(1)
                .atStartOfDay(ASTANA).toInstant()
        }
}
