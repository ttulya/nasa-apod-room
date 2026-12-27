package com.ttulya.apod.events

import com.ttulya.apod.domain.ApodEntry
import com.ttulya.apod.ui.DatePhotoLoadState
import java.io.File
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneOffset

// The date picker and month navigation must use the same interval as EventCatalog.
internal val CalendarYears = 1701..2100
private val firstApodDate = LocalDate.of(1995, 6, 16)

internal fun pickerStartDate(month: YearMonth, selectedDay: LocalDate?, today: LocalDate): LocalDate =
    selectedDay?.takeIf { YearMonth.from(it) == month }
        ?: today.takeIf { YearMonth.from(it) == month }
        ?: month.atDay(1)

// Material DatePicker stores a calendar day as UTC midnight, not local midnight.
internal fun pickerMillis(date: LocalDate): Long =
    date.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()

internal fun pickerDate(millis: Long): LocalDate =
    Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate()

internal fun canRequestPhoto(date: LocalDate, utcToday: LocalDate): Boolean =
    date in firstApodDate..utcToday

internal enum class CalendarPhotoStatus {
    EXACT, LOADING, UNAVAILABLE, FUTURE, BEFORE_APOD
}

internal data class CalendarPhotoPresentation(
    val entry: ApodEntry?,
    val status: CalendarPhotoStatus
) {
    val fromArchive: Boolean get() = entry != null && status != CalendarPhotoStatus.EXACT
}

internal fun calendarPhotoPresentation(
    eventDate: LocalDate,
    exactEntry: ApodEntry?,
    archive: List<ApodEntry>,
    loadState: DatePhotoLoadState?,
    utcToday: LocalDate
): CalendarPhotoPresentation {
    // Only label a record as the date's APOD when its publication date actually matches.
    val exact = exactEntry?.takeIf { it.date == eventDate.toString() }
        ?: archive.firstOrNull { it.date == eventDate.toString() }
    if (exact != null) return CalendarPhotoPresentation(exact, CalendarPhotoStatus.EXACT)

    // Prefer a real, offline photo rather than an arbitrary archive entry (which may be a video).
    val photos = archive.filter { it.mediaType == "image" }
    val fallback = photos.firstOrNull { it.localImagePath?.let { path -> File(path).isFile } == true }
        ?: photos.firstOrNull { it.url.isNotBlank() }
    val status = when {
        eventDate.isAfter(utcToday) -> CalendarPhotoStatus.FUTURE
        eventDate.isBefore(firstApodDate) -> CalendarPhotoStatus.BEFORE_APOD
        loadState == null || loadState == DatePhotoLoadState.LOADING -> CalendarPhotoStatus.LOADING
        else -> CalendarPhotoStatus.UNAVAILABLE
    }
    return CalendarPhotoPresentation(fallback, status)
}
