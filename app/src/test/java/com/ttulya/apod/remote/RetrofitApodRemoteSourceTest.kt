package com.ttulya.apod.remote

import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Test

class RetrofitApodRemoteSourceTest {
    @Test
    fun videoResponseKeepsThumbnailForPreview() {
        val entry = ApodDto(
            date = "2024-01-01",
            title = "  Video sky  ",
            explanation = "  Moving stars  ",
            mediaType = "video",
            url = "https://example.org/video",
            hdUrl = null,
            thumbnailUrl = "https://example.org/preview.jpg",
            copyright = null
        ).toEntry()

        assertEquals("video", entry.mediaType)
        assertEquals("Video sky", entry.title)
        assertEquals("https://example.org/preview.jpg", entry.thumbnailUrl)
    }

    @Test
    fun imageResponseKeepsDateDescriptionAndOptionalHdUrl() {
        val entry = ApodDto(
            date = "2024-02-03",
            title = " Orion",
            explanation = " A nebula ",
            mediaType = "image",
            url = "https://example.org/orion.jpg",
            hdUrl = null,
            thumbnailUrl = null,
            copyright = null
        ).toEntry()

        assertEquals("2024-02-03", entry.date)
        assertEquals("Orion", entry.title)
        assertEquals("A nebula", entry.explanation)
        assertEquals("image", entry.mediaType)
        assertEquals("https://example.org/orion.jpg", entry.url)
        assertNull(entry.hdUrl)
    }

    @Test
    fun emptyExplanationIsRejected() {
        assertThrows(ApodResponseException::class.java) {
            ApodDto("2024-01-01", "Sky", "  ", "image", "https://example.org/sky.jpg", null, null, null)
                .toEntry()
        }
    }

    @Test
    fun missingMediaUrlIsRejectedAsIncompleteResponse() {
        assertThrows(ApodResponseException::class.java) {
            ApodDto("2024-01-01", "Sky", "Stars", "image", null, null, null, null).toEntry()
        }
    }

    @Test
    fun fetchByDateSendsRequestedDateToNasa() = runBlocking {
        var requestedDate: String? = null
        val service = object : ApodService {
            override suspend fun getApod(apiKey: String, date: String?, thumbs: Boolean): ApodDto {
                requestedDate = date
                return ApodDto(date, "Sky", "Stars", "image", "https://example.org/sky.jpg", null, null, null)
            }
        }

        val entry = RetrofitApodRemoteSource(service, "DEMO_KEY").fetchByDate("2024-01-01")

        assertEquals("2024-01-01", requestedDate)
        assertEquals("2024-01-01", entry.date)
    }

    @Test
    fun dateBeforeApodIsRejectedWithoutNetworkCall() {
        val service = object : ApodService {
            override suspend fun getApod(apiKey: String, date: String?, thumbs: Boolean): ApodDto {
                error("Network should not be called")
            }
        }
        val source = RetrofitApodRemoteSource(service, "DEMO_KEY")
        assertThrows(IllegalArgumentException::class.java) {
            runBlocking { source.fetchByDate("1995-06-15") }
        }
    }
}
