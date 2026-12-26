package com.ttulya.apod.widget

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class WidgetDateTest {
    @Test fun skipsNonLeapYears() {
        val today = LocalDate.of(2026, 12, 27)
        assertEquals(LocalDate.of(2024, 2, 29), latestApodDate(2, 29, today))
        assertEquals(LocalDate.of(2020, 2, 29), availableApodDate(2, 29, 2023, -1, today))
    }

    @Test fun respectsApodStartAndFutureDates() {
        val today = LocalDate.of(2026, 3, 1)
        assertNull(availableApodDate(6, 15, 1995, -1, today))
        assertEquals(LocalDate.of(1995, 6, 16), availableApodDate(6, 16, 1995, -1, today))
        assertEquals(LocalDate.of(2025, 12, 1), latestApodDate(12, 1, today))
    }

    @Test fun selectedDayRotatesAcrossYearsAndWraps() {
        val today = LocalDate.of(2026, 12, 27)
        assertEquals(LocalDate.of(2020, 2, 29), nextRotatingApodDate(2, 29, 2024, today))
        assertEquals(LocalDate.of(2024, 2, 29), nextRotatingApodDate(2, 29, 1996, today))
    }
}
