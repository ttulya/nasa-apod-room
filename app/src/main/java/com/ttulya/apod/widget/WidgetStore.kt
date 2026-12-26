package com.ttulya.apod.widget

import android.content.Context
import java.time.LocalDate

internal data class WidgetSelection(
    val followsToday: Boolean,
    val month: Int,
    val day: Int,
    val year: Int
)

internal object WidgetStore {
    private const val NAME = "apod_widget_settings"

    fun load(context: Context, id: Int, today: LocalDate): WidgetSelection {
        val prefs = context.getSharedPreferences(NAME, Context.MODE_PRIVATE)
        val followsToday = prefs.getBoolean("$id.today", true)
        val month = if (followsToday) today.monthValue else prefs.getInt("$id.month", today.monthValue)
        val day = if (followsToday) today.dayOfMonth else prefs.getInt("$id.day", today.dayOfMonth)
        val lastDay = prefs.getString("$id.lastDay", null)
        val year = if (followsToday && lastDay != today.toString()) {
            latestApodDate(month, day, today)?.year ?: today.year
        } else {
            prefs.getInt("$id.year", latestApodDate(month, day, today)?.year ?: today.year)
        }
        if (followsToday && lastDay != today.toString()) {
            prefs.edit().putInt("$id.year", year).putString("$id.lastDay", today.toString()).apply()
        }
        return WidgetSelection(followsToday, month, day, year)
    }

    fun save(context: Context, id: Int, followsToday: Boolean, month: Int, day: Int, today: LocalDate) {
        val year = latestApodDate(month, day, today)?.year ?: today.year
        context.getSharedPreferences(NAME, Context.MODE_PRIVATE).edit()
            .putBoolean("$id.today", followsToday)
            .putInt("$id.month", month)
            .putInt("$id.day", day)
            .putInt("$id.year", year)
            .putString("$id.lastDay", today.toString())
            .apply()
    }

    fun saveYear(context: Context, id: Int, year: Int) {
        context.getSharedPreferences(NAME, Context.MODE_PRIVATE).edit().putInt("$id.year", year).apply()
    }

    fun delete(context: Context, id: Int) {
        val prefs = context.getSharedPreferences(NAME, Context.MODE_PRIVATE)
        prefs.edit().remove("$id.today").remove("$id.month").remove("$id.day")
            .remove("$id.year").remove("$id.lastDay").apply()
    }
}
