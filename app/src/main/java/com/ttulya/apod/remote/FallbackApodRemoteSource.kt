package com.ttulya.apod.remote

import com.ttulya.apod.domain.ApodEntry
import com.ttulya.apod.domain.ApodRemoteSource
import java.net.SocketTimeoutException
import java.time.LocalDate
import kotlinx.coroutines.CancellationException

/** Uses NASA's APOD JSON API first; an article page is only a timeout fallback. */
internal class FallbackApodRemoteSource(
    private val api: ApodRemoteSource,
    private val nasaPages: ApodPageSource
) : ApodRemoteSource {
    override suspend fun fetchToday(): ApodEntry = fetchWithPageFallback(date = null) {
        api.fetchToday()
    }

    override suspend fun fetchByDate(date: String): ApodEntry {
        val requested = LocalDate.parse(date)
        return fetchWithPageFallback(requested) { api.fetchByDate(date) }
    }

    private suspend fun fetchWithPageFallback(
        date: LocalDate?,
        apiRequest: suspend () -> ApodEntry
    ): ApodEntry = try {
        apiRequest()
    } catch (cancelled: CancellationException) {
        throw cancelled
    } catch (apiTimeout: SocketTimeoutException) {
        try {
            nasaPages.fetch(date).also { fallback ->
                // Do not let an article for a neighboring date masquerade as the requested APOD.
                if (date != null && fallback.date != date.toString()) throw apiTimeout
            }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            throw apiTimeout
        }
    }
}
