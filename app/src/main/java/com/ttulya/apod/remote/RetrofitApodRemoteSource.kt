package com.ttulya.apod.remote

import com.google.gson.annotations.SerializedName
import com.ttulya.apod.domain.ApodEntry
import com.ttulya.apod.domain.ApodRemoteSource
import java.time.LocalDate
import java.time.ZoneOffset
import retrofit2.http.GET
import retrofit2.http.Query

internal interface ApodService {
    @GET("planetary/apod")
    suspend fun getApod(
        @Query("api_key") apiKey: String,
        @Query("date") date: String? = null,
        @Query("thumbs") thumbs: Boolean = true
    ): ApodDto
}

internal data class ApodDto(
    val date: String?,
    val title: String?,
    val explanation: String?,
    @SerializedName("media_type") val mediaType: String?,
    val url: String?,
    @SerializedName("hdurl") val hdUrl: String?,
    @SerializedName("thumbnail_url") val thumbnailUrl: String?,
    val copyright: String?
)

internal fun ApodDto.toEntry(): ApodEntry {
    val parsedDate = date?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
        ?: throw ApodResponseException("NASA returned an invalid APOD date")
    val safeTitle = title?.trim()?.takeIf { it.isNotEmpty() }
        ?: throw ApodResponseException("NASA returned an APOD without a title")
    val safeExplanation = explanation?.trim()?.takeIf { it.isNotEmpty() }
        ?: throw ApodResponseException("NASA returned an APOD without an explanation")
    val safeType = mediaType?.trim()?.takeIf { it == "image" || it == "video" }
        ?: throw ApodResponseException("NASA returned an unsupported media type")
    val safeUrl = url?.trim()?.takeIf { it.startsWith("https://") || it.startsWith("http://") }
        ?: throw ApodResponseException("NASA returned an APOD without a media URL")
    return ApodEntry(
        date = parsedDate.toString(),
        title = safeTitle,
        explanation = safeExplanation,
        mediaType = safeType,
        url = safeUrl,
        hdUrl = hdUrl?.takeIf { it.startsWith("https://") || it.startsWith("http://") },
        thumbnailUrl = thumbnailUrl?.takeIf { it.startsWith("https://") || it.startsWith("http://") },
        copyright = copyright?.trim()?.takeIf { it.isNotEmpty() }
    )
}

class ApodResponseException(message: String) : Exception(message)

internal class RetrofitApodRemoteSource(
    private val service: ApodService,
    private val apiKey: String
) : ApodRemoteSource {
    override suspend fun fetchToday(): ApodEntry = service.getApod(apiKey).toEntry()

    override suspend fun fetchByDate(date: String): ApodEntry {
        val requested = runCatching { LocalDate.parse(date) }.getOrNull()
            ?: throw IllegalArgumentException("Date must have yyyy-MM-dd format")
        require(!requested.isBefore(APOD_FIRST_DATE)) { "APOD starts on 1995-06-16" }
        require(!requested.isAfter(LocalDate.now(ZoneOffset.UTC))) { "APOD date is in the future" }
        return service.getApod(apiKey, requested.toString()).toEntry().also {
            if (it.date != requested.toString()) throw ApodResponseException("NASA returned a different APOD date")
        }
    }

    private companion object {
        val APOD_FIRST_DATE: LocalDate = LocalDate.of(1995, 6, 16)
    }
}
