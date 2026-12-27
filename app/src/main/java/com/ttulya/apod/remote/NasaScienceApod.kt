package com.ttulya.apod.remote

import com.ttulya.apod.domain.ApodEntry
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.ResponseBody
import org.jsoup.Jsoup
import retrofit2.http.GET
import retrofit2.http.Url

internal interface NasaSciencePages {
    @GET
    suspend fun get(@Url url: String): ResponseBody
}

internal fun interface ApodPageSource {
    suspend fun fetch(date: LocalDate?): ApodEntry
}

/** Reads the same APOD from NASA Science if the JSON endpoint is unavailable. */
internal class NasaScienceApod(private val pages: NasaSciencePages) : ApodPageSource {
    override suspend fun fetch(date: LocalDate?): ApodEntry {
        val address = if (date == null) {
            "https://science.nasa.gov/apod/"
        } else {
            val shortDate = date.format(DateTimeFormatter.ofPattern("yyMMdd", Locale.US))
            "https://apod.nasa.gov/apod/ap$shortDate.html"
        }
        return withContext(Dispatchers.IO) {
            pages.get(address).use { parsePage(it.string(), address, date) }
        }
    }

    companion object {
        internal fun parsePage(html: String, address: String, requested: LocalDate?): ApodEntry {
            val hero = Jsoup.parse(html, address).selectFirst(".hds-media-detail-hero")
                ?: throw ApodResponseException("APOD article missing")
            val metadata = mutableMapOf<String, String>()
            hero.select(".media-detail-hero__meta-row").forEach { row ->
                val key: String? = row.selectFirst("th")?.text()?.trimEnd(':')
                val value: String? = row.selectFirst("td")?.text()
                if (key != null && value != null) metadata[key] = value
            }
            val dateText = metadata["Date"]
            val date = dateText?.let { value ->
                runCatching { LocalDate.parse(value, DateTimeFormatter.ofPattern("MMMM d, uuuu", Locale.US)) }.getOrNull()
            } ?: throw ApodResponseException("APOD article date missing")
            if (requested != null && date != requested) throw ApodResponseException("APOD returned another date")
            val media = hero.selectFirst(".media-detail-hero__media")
            val video = media?.selectFirst("iframe[src], video[src], video source[src]")?.absUrl("src")
            val image = media?.selectFirst("img[src]")?.absUrl("src")
            val fullImage = media?.selectFirst("a[href*=assets.science.nasa.gov]")?.absUrl("href")
            return ApodDto(
                date = date.toString(),
                title = hero.selectFirst("h1, h2")?.text(),
                explanation = hero.selectFirst(".media-detail-hero__description")?.text()
                    ?.removePrefix("Explanation:")?.trim(),
                mediaType = if (video != null) "video" else "image",
                url = video ?: image ?: fullImage,
                hdUrl = fullImage,
                thumbnailUrl = if (video != null) image else null,
                copyright = metadata["Credit"]
            ).toEntry()
        }
    }
}
