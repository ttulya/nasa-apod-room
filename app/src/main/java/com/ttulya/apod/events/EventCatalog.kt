package com.ttulya.apod.events

import android.content.Context
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.ZonedDateTime
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class EventCatalogResult(
    val events: List<AstronomyEvent>,
    val moonPhasesUnavailable: Boolean
)

/** 2027 NASA/IMO dates are bundled; lunar phases are fetched from USNO and cached. */
object EventCatalog {
    val astanaZone: ZoneId = ZoneId.of("Asia/Almaty")
    private const val NASA_2027 = "https://eclipse.gsfc.nasa.gov/OH/OH2027.html"
    private const val IMO_2027 = "https://www.imo.net/meteor-shower-calendar-2027/"

    fun curated(year: Int): List<AstronomyEvent> = when (year) {
        2027 -> curated2027.sortedBy { it.time }
        else -> emptyList()
    }

    suspend fun forYear(context: Context, year: Int): EventCatalogResult = withContext(Dispatchers.IO) {
        require(year in 1701..2100)
        val currentMoon = runCatching { MoonPhaseSource.load(context, year) }
        val previousMoon = runCatching { MoonPhaseSource.load(context, year - 1) }
        val all = currentMoon.getOrDefault(emptyList()) + previousMoon.getOrDefault(emptyList()) +
            curated(year) + curated(year - 1)
        EventCatalogResult(
            events = all.distinctBy { it.id }.sortedBy { it.time },
            moonPhasesUnavailable = currentMoon.isFailure
        )
    }

    /** Used by reminders. Network work stays on IO; bundled 2027 events remain available offline. */
    suspend fun upcoming(context: Context, withinDays: Int = 30): List<AstronomyEvent> = withContext(Dispatchers.IO) {
        require(withinDays in 1..366)
        val today = LocalDate.now(astanaZone)
        val end = today.plusDays(withinDays.toLong())
        val years = (today.year - 1..end.year).toList()
        val bundled = years.flatMap(::curated)
        val moon = years.flatMap { year ->
            runCatching { MoonPhaseSource.load(context, year) }.getOrDefault(emptyList())
        }
        (bundled + moon).distinctBy { it.id }
            .filter { it.time.toLocalDate() in today..end }
            .sortedBy { it.time }
    }

    private fun eclipse(
        month: Int, day: Int, hourUtc: Int, minuteUtc: Int,
        id: String, title: String, visibility: String
    ) = AstronomyEvent(
        title = title,
        type = AstronomyEventType.ECLIPSE,
        time = LocalDateTime.of(2027, month, day, hourUtc, minuteUtc)
            .atZone(ZoneOffset.UTC).withZoneSameInstant(astanaZone),
        sourceUrl = NASA_2027,
        id = "eclipse-2027-$id",
        sourceYear = 2027,
        timingNote = "Момент наибольшего затмения по NASA",
        visibilityNote = visibility
    )

    private fun meteor(
        month: Int, day: Int, id: String, title: String, night: String, note: String
    ) = AstronomyEvent(
        title = title,
        type = AstronomyEventType.METEOR_SHOWER,
        // Date marker only: IMO gives a peak night, not an exact Astana maximum.
        time = LocalDate.of(2027, month, day).atStartOfDay(astanaZone),
        sourceUrl = IMO_2027,
        id = "meteor-2027-$id",
        sourceYear = 2027,
        hasExactTime = false,
        timingNote = "Ночь $night (прогноз IMO)",
        visibilityNote = note
    )

    private val curated2027 = listOf(
        AstronomyEvent(
            title = "Максимум Квадрантид",
            type = AstronomyEventType.METEOR_SHOWER,
            time = LocalDateTime.of(2027, 1, 4, 3, 25).atZone(ZoneOffset.UTC)
                .withZoneSameInstant(astanaZone),
            sourceUrl = "https://www.imo.net/files/data/calendar/cal2027.pdf",
            id = "meteor-2027-quadrantids",
            sourceYear = 2027,
            timingNote = "Расчётный максимум по IMO; наблюдать лучше до рассвета",
            visibilityNote = "Северные широты благоприятны; погода и освещение влияют на наблюдение."
        ),
        eclipse(2, 6, 16, 0, "solar-annular", "Кольцеобразное солнечное затмение",
            "Кольцевая фаза проходит по Южной Америке и Западной Африке; для Астаны видимость не заявлена."),
        eclipse(2, 20, 23, 13, "lunar-penumbral-feb", "Полутеневое лунное затмение",
            "NASA указывает Азию среди регионов видимости; местные условия в Астане проверьте отдельно."),
        meteor(4, 21, "lyrids", "Максимум Лирид", "21–22 апреля",
            "Для северного полушария; полная Луна может мешать наблюдению."),
        AstronomyEvent(
            title = "Анонс сближения четырёх планет",
            type = AstronomyEventType.PLANET_ALIGNMENT,
            // Star Walk says "around April 18", without a local Astana viewing hour.
            time = LocalDate.of(2027, 4, 18).atStartOfDay(astanaZone),
            sourceUrl = "https://starwalk.space/en/infographics/planetary-alignment",
            id = "alignment-2027-apr18",
            sourceYear = 2027,
            hasExactTime = false,
            timingNote = "Около 18 апреля 2027 года; Меркурий, Венера, Сатурн и Нептун",
            visibilityNote = "Анонс Star Walk, видимость из Астаны не подтверждена. Наблюдение сложное; для Нептуна нужен телескоп."
        ),
        meteor(5, 5, "eta-aquariids", "Максимум Эта-Акварид", "5–6 мая",
            "Лучше видно в южных широтах; из Астаны радиант низко перед рассветом."),
        eclipse(7, 18, 16, 3, "lunar-penumbral-jul", "Полутеневое лунное затмение",
            "Величина по NASA — 0,0014: практически неразличимо глазом; местная видимость не подтверждена."),
        eclipse(8, 2, 10, 7, "solar-total", "Полное солнечное затмение",
            "Полная фаза проходит через Южную Европу, Северную Африку и Ближний Восток; видимость в Астане не подтверждена."),
        meteor(8, 12, "perseids", "Максимум Персеид", "12–13 августа",
            "Северное полушарие; яркая Луна может мешать наблюдению."),
        eclipse(8, 17, 7, 14, "lunar-penumbral-aug", "Полутеневое лунное затмение",
            "Основные регионы видимости — Тихий океан и Америки; видимость в Астане не подтверждена."),
        meteor(10, 21, "orionids", "Максимум Орионид", "21–22 октября",
            "Убывающая Луна может мешать наблюдению."),
        meteor(11, 16, "leonids", "Максимум Леонид", "16–17 ноября",
            "Убывающая Луна может мешать наблюдению."),
        meteor(12, 13, "geminids", "Максимум Геминид", "13–14 декабря",
            "Полная Луна существенно мешает наблюдению неярких метеоров.")
    )
}
