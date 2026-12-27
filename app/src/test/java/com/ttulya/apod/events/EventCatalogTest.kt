package com.ttulya.apod.events

import java.time.LocalDate
import java.time.LocalTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class EventCatalogTest {
    @Test fun curated2027IsTraceableAndSorted() {
        val events = EventCatalog.curated(2027)
        assertEquals(13, events.size)
        assertEquals(events.size, events.map { it.id }.distinct().size)
        assertEquals(events.sortedBy { it.time }, events)
        assertTrue(events.all { it.sourceYear == 2027 && it.sourceUrl.startsWith("https://") })
        assertEquals(5, events.count { it.type == AstronomyEventType.ECLIPSE })
        assertEquals(1, events.count { it.type == AstronomyEventType.PLANET_ALIGNMENT })
        assertTrue(EventCatalog.curated(2028).isEmpty())
    }

    @Test fun astronomyTimesAndDateOnlyNightsAreDistinct() {
        val events = EventCatalog.curated(2027)
        val februaryLunar = events.single { it.id == "eclipse-2027-lunar-penumbral-feb" }
        assertEquals(LocalDate.of(2027, 2, 21), februaryLunar.time.toLocalDate())
        assertEquals(LocalTime.of(4, 13), februaryLunar.time.toLocalTime())

        val lyrids = events.single { it.id == "meteor-2027-lyrids" }
        assertEquals(LocalDate.of(2027, 4, 21), lyrids.time.toLocalDate())
        assertFalse(lyrids.hasExactTime)
        assertTrue(lyrids.timingNote!!.contains("21–22 апреля"))
        assertTrue(events.filter { it.type == AstronomyEventType.METEOR_SHOWER }
            .filterNot { it.id == "meteor-2027-quadrantids" }.all { !it.hasExactTime })
        val alignment = events.single { it.id == "alignment-2027-apr18" }
        assertFalse(alignment.hasExactTime)
        assertTrue(alignment.visibilityNote!!.contains("Астаны не подтверждена"))
    }
}
