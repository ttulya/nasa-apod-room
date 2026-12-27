package com.ttulya.apod.ui

import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertTrue
import org.junit.Test
import retrofit2.HttpException
import retrofit2.Response
import java.io.IOException
import java.net.SocketTimeoutException

class ApodErrorMessageTest {
    @Test
    fun timeoutMessageSuggestsRetry() {
        assertTrue(SocketTimeoutException().toApodUserMessage().contains("долго не отвечает"))
    }

    @Test
    fun offlineMessageMentionsSavedPhotos() {
        assertTrue(IOException("offline").toApodUserMessage().contains("Сохранённые снимки доступны"))
    }

    @Test
    fun invalidApiKeyHasConfigurationHint() {
        assertTrue(httpError(403).toApodUserMessage().contains("NASA_API_KEY"))
    }

    @Test
    fun rateLimitHasHumanReadableMessage() {
        assertTrue(httpError(429).toApodUserMessage().contains("ограничила число запросов"))
    }

    @Test
    fun serverErrorHasHumanReadableMessage() {
        assertTrue(httpError(503).toApodUserMessage().contains("Сервер NASA временно недоступен"))
    }

    private fun httpError(code: Int) = HttpException(
        Response.error<Unit>(code, "error".toResponseBody())
    )
}
