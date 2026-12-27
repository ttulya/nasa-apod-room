package com.ttulya.apod.remote

import com.ttulya.apod.domain.ApodEntry
import com.ttulya.apod.domain.ApodRemoteSource
import java.time.LocalDate

/** Uses NASA's APOD JSON API first, then its public APOD article pages. */
internal class FallbackApodRemoteSource(
    private val api: ApodRemoteSource,
    private val nasaPages: NasaScienceApod
) : ApodRemoteSource {
    override suspend fun fetchToday(): ApodEntry = try {
        api.fetchToday()
    } catch (apiError: Exception) {
        runCatching { nasaPages.fetch(null) }.getOrElse { throw apiError }
    }

    override suspend fun fetchByDate(date: String): ApodEntry {
        val requested = LocalDate.parse(date)
        return try {
            api.fetchByDate(date)
        } catch (apiError: Exception) {
            runCatching { nasaPages.fetch(requested) }.getOrElse { throw apiError }
        }
    }
}
