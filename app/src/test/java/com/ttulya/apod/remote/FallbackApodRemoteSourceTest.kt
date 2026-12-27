package com.ttulya.apod.remote

import com.ttulya.apod.domain.ApodEntry
import com.ttulya.apod.domain.ApodRemoteSource
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.runBlocking
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Test
import retrofit2.HttpException
import retrofit2.Response

class FallbackApodRemoteSourceTest {
    @Test
    fun apiTimeoutCanUseNasaArticleFallback() = runBlocking {
        val expected = sample
        val source = FallbackApodRemoteSource(
            api = failingApi(SocketTimeoutException("API timed out")),
            nasaPages = ApodPageSource { expected }
        )

        assertEquals(expected, source.fetchByDate(expected.date))
    }

    @Test
    fun apiTimeoutCanUseReachableNasaArticleFallback() = runBlocking {
        val source = FallbackApodRemoteSource(
            api = failingApi(SocketTimeoutException("APOD timed out")),
            nasaPages = ApodPageSource { sample }
        )

        assertEquals(sample, source.fetchToday())
    }

    @Test
    fun rateLimitErrorIsNotHiddenByNasaArticleFallback() = runBlocking {
        var fallbackCalled = false
        val apiError = HttpException(Response.error<ApodDto>(429, "rate limited".toResponseBody()))
        val source = FallbackApodRemoteSource(
            api = failingApi(apiError),
            nasaPages = ApodPageSource {
                fallbackCalled = true
                sample
            }
        )

        val thrown = assertThrows(HttpException::class.java) {
            runBlocking { source.fetchToday() }
        }
        assertEquals(429, thrown.code())
        assertFalse(fallbackCalled)
    }

    @Test
    fun mismatchedDateFromFallbackIsRejected() {
        val source = FallbackApodRemoteSource(
            api = failingApi(SocketTimeoutException("API timed out")),
            nasaPages = ApodPageSource { sample.copy(date = "2024-01-03") }
        )

        assertThrows(SocketTimeoutException::class.java) {
            runBlocking { source.fetchByDate(sample.date) }
        }
    }

    @Test
    fun noInternetFailureDoesNotStartAnotherNetworkRequest() {
        var fallbackCalled = false
        val source = FallbackApodRemoteSource(
            api = failingApi(UnknownHostException("offline")),
            nasaPages = ApodPageSource {
                fallbackCalled = true
                sample
            }
        )

        assertThrows(UnknownHostException::class.java) {
            runBlocking { source.fetchToday() }
        }
        assertFalse(fallbackCalled)
    }

    @Test
    fun cancellationIsNotSwallowedByFallback() {
        var fallbackCalled = false
        val source = FallbackApodRemoteSource(
            api = failingApi(CancellationException("cancelled")),
            nasaPages = ApodPageSource {
                fallbackCalled = true
                sample
            }
        )

        assertThrows(CancellationException::class.java) {
            runBlocking { source.fetchToday() }
        }
        assertFalse(fallbackCalled)
    }

    @Test
    fun invalidDateDoesNotStartFallbackRequest() {
        var fallbackCalled = false
        val source = FallbackApodRemoteSource(
            api = failingApi(IllegalArgumentException("future date")),
            nasaPages = ApodPageSource {
                fallbackCalled = true
                sample
            }
        )

        assertThrows(IllegalArgumentException::class.java) {
            runBlocking { source.fetchToday() }
        }
        assertFalse(fallbackCalled)
    }

    private fun failingApi(error: Exception) = object : ApodRemoteSource {
        override suspend fun fetchToday(): ApodEntry = throw error
        override suspend fun fetchByDate(date: String): ApodEntry = throw error
    }

    private companion object {
        val sample = ApodEntry(
            date = "2024-01-02",
            title = "Stars",
            explanation = "A sky full of stars",
            mediaType = "image",
            url = "https://example.org/stars.jpg"
        )
    }
}
