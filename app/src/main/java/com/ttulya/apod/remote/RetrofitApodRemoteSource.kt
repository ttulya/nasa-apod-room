package com.ttulya.apod.remote

import com.google.gson.annotations.SerializedName
import com.ttulya.apod.domain.ApodEntry
import com.ttulya.apod.domain.ApodRemoteSource
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale
import org.jsoup.Jsoup
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query

internal interface ApodService {
    @GET("wp-json/wp/v2/apod-basic/{dateCode}")
    suspend fun getApod(
        @Path("dateCode") dateCode: String,
        @Query("api_key") apiKey: String
    ): ApodDto

    @GET("wp-json/wp/v2/apod-basic/")
    suspend fun getLatest(
        @Query("api_key") apiKey: String,
        @Query("per_page") perPage: Int = 1
    ): List<ApodDto>
}

internal data class ApodDto(
    val date: String?,
    val title: String?,
    val explanation: String?,
    @SerializedName("media_type") val mediaType: String?,
    val url: String?,
    @SerializedName("hdurl") val hdUrl: String?,
    @SerializedName("thumbnail_url") val thumbnailUrl: String?,
    val copyright: String?,
    val permalink: String? = null,
    @SerializedName("basic_html") val basicHtml: String? = null
)

private fun String?.webUrl(): String? = this?.trim()?.takeIf {
    it.startsWith("https://") || it.startsWith("http://")
}

internal fun ApodDto.toEntry(): ApodEntry {
    val parsedDate = date?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
        ?: throw ApodResponseException("NASA returned an invalid APOD date")
    val safeTitle = title?.trim()?.takeIf { it.isNotEmpty() }
        ?: throw ApodResponseException("NASA returned an APOD without a title")
    val safeExplanation = explanation?.trim()?.takeIf { it.isNotEmpty() }
        ?: throw ApodResponseException("NASA returned an APOD without an explanation")
    val safeType = when (mediaType?.trim()?.lowercase(Locale.US)) {
        "image" -> "image"
        "video", "iframe" -> "video"
        else -> throw ApodResponseException("NASA returned an unsupported media type")
    }
    // The Science API's url points to the article. hdurl is the actual image
    // or a video preview. Older article fallback responses already contain media URLs.
    val article = permalink.webUrl()
    val mediaUrl = if (article != null) {
        if (safeType == "video") article
        else hdUrl.webUrl() ?: basicHtml?.let {
            Jsoup.parse(it).selectFirst("img[src]")?.attr("src").webUrl()
        }
    } else url.webUrl()
    if (mediaUrl == null) throw ApodResponseException("NASA returned an APOD without a media URL")
    return ApodEntry(
        date = parsedDate.toString(),
        title = safeTitle,
        explanation = safeExplanation,
        mediaType = safeType,
        url = mediaUrl,
        hdUrl = if (safeType == "image") hdUrl.webUrl() else null,
        thumbnailUrl = thumbnailUrl.webUrl() ?: if (safeType == "video") hdUrl.webUrl() else null,
        copyright = copyright?.trim()?.takeIf { it.isNotEmpty() }
    )
}

class ApodResponseException(message: String) : Exception(message)

internal class RetrofitApodRemoteSource(
    private val service: ApodService,
    private val apiKey: String
) : ApodRemoteSource {
    override suspend fun fetchToday(): ApodEntry {
        // NASA may publish after the local day has started. Keep the actual
        // publication date when displaying the most recent available entry.
        val latest = service.getLatest(apiKey).firstOrNull()
            ?: throw ApodResponseException("NASA returned no APOD entries")
        return latest.toEntry().also {
            if (LocalDate.parse(it.date).isAfter(LocalDate.now(ZoneOffset.UTC).plusDays(1))) {
                throw ApodResponseException("NASA returned a future APOD date")
            }
        }
    }

    override suspend fun fetchByDate(date: String): ApodEntry {
        val requested = runCatching { LocalDate.parse(date) }.getOrNull()
            ?: throw IllegalArgumentException("Date must have yyyy-MM-dd format")
        require(!requested.isBefore(APOD_FIRST_DATE)) { "APOD starts on 1995-06-16" }
        require(!requested.isAfter(LocalDate.now(ZoneOffset.UTC).plusDays(1))) { "APOD date is in the future" }
        val code = requested.format(DateTimeFormatter.ofPattern("yyMMdd", Locale.US))
        return service.getApod(code, apiKey).toEntry().also {
            if (it.date != requested.toString()) throw ApodResponseException("NASA returned a different APOD date")
        }
    }

    private companion object {
        val APOD_FIRST_DATE: LocalDate = LocalDate.of(1995, 6, 16)
    }
}
