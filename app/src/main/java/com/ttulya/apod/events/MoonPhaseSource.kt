package com.ttulya.apod.events

import android.content.Context
import java.io.File
import java.net.URL
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import org.json.JSONObject

/** USNO gives phase times in Universal Time. We show them in Astana time. */
object MoonPhaseSource {
    private const val BASE = "https://aa.usno.navy.mil/api/moon/phases/year?year="
    private val astana = ZoneId.of("Asia/Almaty")

    fun load(context: Context, year: Int): List<AstronomyEvent> {
        require(year in 1700..2100)
        if (year in 2025..2027) {
            return context.assets.open("moon_phases/$year.json").bufferedReader().use { parse(it.readText()) }
        }
        val cache = File(File(context.filesDir, "moon_phases").apply { mkdirs() }, "$year.json")
        val json = if (cache.exists()) {
            cache.readText()
        } else {
            val connection = URL("$BASE$year").openConnection().apply {
                connectTimeout = 5_000
                readTimeout = 5_000
            }
            connection.getInputStream().bufferedReader().use { it.readText() }.also { cache.writeText(it) }
        }
        return parse(json)
    }

    fun parse(json: String): List<AstronomyEvent> {
        val root = JSONObject(json)
        val entries = root.getJSONArray("phasedata")
        return (0 until entries.length()).mapNotNull { index ->
            val entry = entries.getJSONObject(index)
            val name = when (entry.getString("phase")) {
                "New Moon" -> "Новолуние"
                "First Quarter" -> "Первая четверть"
                "Full Moon" -> "Полнолуние"
                "Last Quarter" -> "Последняя четверть"
                else -> return@mapNotNull null
            }
            val utc = LocalDateTime.of(
                entry.getInt("year"), entry.getInt("month"), entry.getInt("day"),
                LocalTime.parse(entry.getString("time")).hour,
                LocalTime.parse(entry.getString("time")).minute
            )
            AstronomyEvent(name, AstronomyEventType.MOON_PHASE,
                utc.atZone(ZoneId.of("UTC")).withZoneSameInstant(astana),
                "https://aa.usno.navy.mil/data/MoonPhases")
        }
    }
}
