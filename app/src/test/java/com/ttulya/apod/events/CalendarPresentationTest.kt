package com.ttulya.apod.events

import com.ttulya.apod.domain.ApodEntry
import com.ttulya.apod.ui.DatePhotoLoadState
import java.io.File
import java.time.LocalDate
import java.time.YearMonth
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CalendarPresentationTest {
    private val today = LocalDate.of(2026, 12, 27)
    private val eventDay = LocalDate.of(2026, 12, 24)
    private val archivePhoto = photo("2022-09-05")

    @Test fun pickerOpensOnDisplayedMonthWithoutForgettingSelectedDay() {
        val february = YearMonth.of(2024, 2)
        val leapDay = february.atDay(29)
        assertEquals(leapDay, pickerStartDate(february, leapDay, today))
        assertEquals(february.atDay(1), pickerStartDate(february, null, today))
        assertEquals(february.atDay(1), pickerStartDate(february, eventDay, today))
        assertEquals(today, pickerStartDate(YearMonth.from(today), null, today))
    }

    @Test fun pickerRoundTripsLeapDayAndCalendarBoundsInUtc() {
        listOf(
            LocalDate.of(CalendarYears.first, 1, 1),
            LocalDate.of(2024, 2, 29),
            today,
            LocalDate.of(CalendarYears.last, 12, 31)
        ).forEach { date -> assertEquals(date, pickerDate(pickerMillis(date))) }
    }

    @Test fun requestsOnlyApodDatesThatCanBePublished() {
        assertFalse(canRequestPhoto(LocalDate.of(1995, 6, 15), today))
        assertTrue(canRequestPhoto(LocalDate.of(1995, 6, 16), today))
        assertTrue(canRequestPhoto(today, today))
        assertFalse(canRequestPhoto(today.plusDays(1), today))
    }

    @Test fun exactPhotoReplacesFallbackAndOpensItsOwnPublicationDate() {
        val exact = photo(eventDay.toString())
        val first = calendarPhotoPresentation(eventDay, null, listOf(archivePhoto), DatePhotoLoadState.LOADING, today)
        assertTrue(first.fromArchive)
        assertEquals(CalendarPhotoStatus.LOADING, first.status)
        assertEquals(archivePhoto.date, first.entry?.date)

        val loaded = calendarPhotoPresentation(eventDay, exact, listOf(archivePhoto), DatePhotoLoadState.READY, today)
        assertFalse(loaded.fromArchive)
        assertEquals(CalendarPhotoStatus.EXACT, loaded.status)
        assertEquals(eventDay.toString(), loaded.entry?.date)

        val alreadySaved = calendarPhotoPresentation(eventDay, null, listOf(exact), null, today)
        assertEquals(CalendarPhotoStatus.EXACT, alreadySaved.status)
        assertEquals(exact, alreadySaved.entry)
    }

    @Test fun archiveFallbackNeverPretendsToBeEventPhotoOrUsesVideo() {
        val video = photo("2026-12-26").copy(mediaType = "video")
        val result = calendarPhotoPresentation(
            eventDay, archivePhoto, listOf(video, archivePhoto), DatePhotoLoadState.UNAVAILABLE, today
        )
        assertEquals(CalendarPhotoStatus.UNAVAILABLE, result.status)
        assertEquals(archivePhoto, result.entry)
        assertTrue(result.fromArchive)

        val noImage = calendarPhotoPresentation(eventDay, null, listOf(video), null, today)
        assertNull(noImage.entry)
        assertFalse(noImage.fromArchive)
        assertEquals(CalendarPhotoStatus.LOADING, noImage.status)
    }

    @Test fun cachedArchiveImagePreferredForOfflineCard() {
        val file = File.createTempFile("apod", ".jpg")
        try {
            val cached = photo("2022-07-14").copy(localImagePath = file.absolutePath)
            val result = calendarPhotoPresentation(
                eventDay, null, listOf(archivePhoto, cached), DatePhotoLoadState.LOADING, today
            )
            assertEquals(cached, result.entry)
            assertTrue(result.fromArchive)
        } finally {
            file.delete()
        }
    }

    @Test fun futureAndPreApodDatesAreNotPresentedAsLoading() {
        val future = calendarPhotoPresentation(today.plusDays(1), null, listOf(archivePhoto), null, today)
        assertEquals(CalendarPhotoStatus.FUTURE, future.status)
        assertEquals(archivePhoto.date, future.entry?.date)

        val beforeApod = calendarPhotoPresentation(LocalDate.of(1800, 1, 1), null, emptyList(), null, today)
        assertEquals(CalendarPhotoStatus.BEFORE_APOD, beforeApod.status)
        assertNull(beforeApod.entry)
    }

    private fun photo(date: String) = ApodEntry(
        date = date, title = "NASA APOD", explanation = "Description",
        mediaType = "image", url = "https://example.com/image.jpg"
    )
}
