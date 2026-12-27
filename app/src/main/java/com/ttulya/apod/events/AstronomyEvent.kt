package com.ttulya.apod.events

import java.time.ZonedDateTime

enum class AstronomyEventType { MOON_PHASE, METEOR_SHOWER, ECLIPSE, PLANET_ALIGNMENT }

data class AstronomyEvent(
    val title: String,
    val type: AstronomyEventType,
    val time: ZonedDateTime,
    val sourceUrl: String,
    val id: String = "${type.name}:${time.toInstant()}",
    val sourceYear: Int? = null,
    val hasExactTime: Boolean = true,
    val timingNote: String? = null,
    val visibilityNote: String? = null
)
