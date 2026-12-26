package com.ttulya.apod.remote

import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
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
    fun emptyExplanationIsRejected() {
        assertThrows(ApodResponseException::class.java) {
            ApodDto("2024-01-01", "Sky", "  ", "image", "https://example.org/sky.jpg", null, null, null)
                .toEntry()
        }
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
