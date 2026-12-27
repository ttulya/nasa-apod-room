package com.ttulya.apod.sync

import java.io.IOException
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SyncLogicTest {
    private val astana = ZoneId.of("Asia/Almaty")

    @Test fun networkAndServerErrorsRetryButBadRequestDoesNot() {
        assertTrue(SyncRetryPolicy.shouldRetry(IOException("offline")))
        assertTrue(SyncRetryPolicy.isTransientHttpStatus(408))
        assertTrue(SyncRetryPolicy.isTransientHttpStatus(429))
        assertTrue(SyncRetryPolicy.isTransientHttpStatus(503))
        assertFalse(SyncRetryPolicy.isTransientHttpStatus(400))
        assertFalse(SyncRetryPolicy.isTransientHttpStatus(403))
    }

    @Test fun datedEventReminderUsesAstanaEveningBeforeEvent() {
        val event = LocalDate.of(2027, 3, 8).atStartOfDay(astana)
        val reminder = ReminderTiming.reminderAt(event, hasExactTime = false)

        assertEquals(LocalDateTime.of(2027, 3, 7, 18, 0),
            reminder.atZone(astana).toLocalDateTime())
        assertEquals(LocalDate.of(2027, 3, 9).atStartOfDay(astana).toInstant(),
            ReminderTiming.expiresAt(event, hasExactTime = false))
    }

    @Test fun exactEventReminderIsOneDayBeforeSameInstant() {
        val event = LocalDateTime.of(2027, 8, 12, 21, 30).atZone(astana)
        assertEquals(event.minusDays(1).toInstant(),
            ReminderTiming.reminderAt(event, hasExactTime = true))
        assertEquals(event.toInstant(), ReminderTiming.expiresAt(event, hasExactTime = true))
    }
}
