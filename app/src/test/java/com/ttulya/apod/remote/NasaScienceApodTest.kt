package com.ttulya.apod.remote

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class NasaScienceApodTest {
    @Test
    fun parsesVideoAndItsPosterFromNasaArticle() {
        val date = LocalDate.of(2024, 2, 19)
        val entry = NasaScienceApod.parsePage(videoArticle, "https://science.nasa.gov/apod/", date)

        assertEquals(date.toString(), entry.date)
        assertEquals("Looking Sideways from the Parker Solar Probe", entry.title)
        assertEquals("video", entry.mediaType)
        assertEquals("https://www.youtube.com/embed/example", entry.url)
        assertEquals("https://science.nasa.gov/poster.jpg", entry.thumbnailUrl)
    }

    @Test
    fun rejectsArticleForAnotherDate() {
        val date = LocalDate.of(2024, 2, 19)
        val otherDay = videoArticle.replace("February 19, 2024", "February 20, 2024")

        assertThrows(ApodResponseException::class.java) {
            NasaScienceApod.parsePage(otherDay, "https://science.nasa.gov/apod/", date)
        }
    }

    private companion object {
        val videoArticle = """
            <div class="hds-media-detail-hero">
              <div class="media-detail-hero__meta-row"><table><tr><th>Date:</th><td>February 19, 2024</td></tr></table></div>
              <h1>Looking Sideways from the Parker Solar Probe</h1>
              <div class="media-detail-hero__description">Explanation: A solar time-lapse.</div>
              <div class="media-detail-hero__media">
                <iframe src="https://www.youtube.com/embed/example"></iframe>
                <img src="/poster.jpg" />
              </div>
            </div>
        """.trimIndent()
    }
}
