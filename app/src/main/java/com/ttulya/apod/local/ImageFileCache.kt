package com.ttulya.apod.local

import android.content.Context
import android.graphics.BitmapFactory
import com.ttulya.apod.domain.ApodEntry
import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

internal class ImageDownloadException(val statusCode: Int) : IOException("Image HTTP $statusCode")

/** Stores APOD images in private app files so archive images work without a network. */
class ImageFileCache(private val context: Context) {
    suspend fun cache(entry: ApodEntry): String? = withContext(Dispatchers.IO) {
        if (entry.mediaType != "image") return@withContext null
        if (!entry.date.matches(Regex("\\d{4}-\\d{2}-\\d{2}"))) return@withContext null
        val existing = entry.localImagePath?.let(::File)
        if (existing?.isFile == true && existing.length() > 0) return@withContext existing.absolutePath

        val folder = File(context.filesDir, "apod-images")
        if (!folder.isDirectory && !folder.mkdirs() && !folder.isDirectory) {
            throw IOException("Cannot create image cache")
        }
        val target = File(folder, "${entry.date}.image")
        if (target.isFile && target.length() > 0) return@withContext target.absolutePath
        val connection = URL(entry.url).openConnection() as HttpURLConnection
        val temporary = File.createTempFile("${entry.date}-", ".part", folder)
        try {
            connection.connectTimeout = 10_000
            connection.readTimeout = 15_000
            connection.instanceFollowRedirects = true
            val status = connection.responseCode
            if (status != HttpURLConnection.HTTP_OK) throw ImageDownloadException(status)
            connection.inputStream.use { input ->
                temporary.outputStream().use { output ->
                    val buffer = ByteArray(8192)
                    var total = 0L
                    while (true) {
                        val count = input.read(buffer)
                        if (count < 0) break
                        total += count
                        check(total <= 12L * 1024 * 1024) { "Image exceeds cache limit" }
                        output.write(buffer, 0, count)
                    }
                }
            }
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(temporary.absolutePath, bounds)
            check(bounds.outWidth > 0 && bounds.outHeight > 0) { "Invalid image" }
            check(temporary.renameTo(target) || (target.isFile && target.length() > 0)) {
                "Could not store image"
            }
            target.absolutePath
        } finally {
            connection.disconnect()
            temporary.delete()
        }
    }
}
