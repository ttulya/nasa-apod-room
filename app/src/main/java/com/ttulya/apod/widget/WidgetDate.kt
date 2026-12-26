package com.ttulya.apod.widget

import java.time.LocalDate
import java.time.YearMonth

private val apodStart = LocalDate.of(1995, 6, 16)

/** Finds an APOD date for the same month and day, skipping leap-day gaps. */
fun availableApodDate(month: Int, day: Int, fromYear: Int, direction: Int, today: LocalDate): LocalDate? {
    require(direction == -1 || direction == 1)
    val lastYear = today.year
    for (year in generateSequence(fromYear) { it + direction }.take(200)) {
        if (year < apodStart.year || year > lastYear) return null
        if (month !in 1..12 || day !in 1..YearMonth.of(year, month).lengthOfMonth()) continue
        val date = LocalDate.of(year, month, day)
        if (date >= apodStart && date <= today) return date
    }
    return null
}

fun latestApodDate(month: Int, day: Int, today: LocalDate): LocalDate? =
    availableApodDate(month, day, today.year, -1, today)

/** Advances a selected calendar day through older APOD years, then wraps around. */
fun nextRotatingApodDate(month: Int, day: Int, currentYear: Int, today: LocalDate): LocalDate? =
    availableApodDate(month, day, currentYear - 1, -1, today)
        ?: latestApodDate(month, day, today)
