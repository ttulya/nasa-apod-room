package com.ttulya.apod.local

import android.content.Context
import java.io.File
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Room holds the original bytes. Files are a display cache that can be rebuilt offline. */
internal class RoomImageArchive(context: Context, private val database: ApodDatabase) {
    private val directory = File(context.filesDir, "apod-images")
    private val chunks = database.imageChunkDao()

    suspend fun readChunks(date: String, file: File): List<ImageChunkEntity> = withContext(Dispatchers.IO) {
        val result = mutableListOf<ImageChunkEntity>()
        file.inputStream().use { input ->
            val buffer = ByteArray(256 * 1024)
            while (true) {
                val count = input.read(buffer)
                if (count < 0) break
                if (count > 0) result += ImageChunkEntity(date, result.size, buffer.copyOf(count))
            }
        }
        if (result.isEmpty()) throw IOException("Empty image")
        result
    }

    /** Import files from version 1 and restore missing display files from Room. */
    suspend fun reconcile() = withContext(Dispatchers.IO) {
        val dao = database.apodDao()
        for (entry in dao.listEntries()) {
            if (entry.mediaType != "image") continue
            val file = entry.localImagePath?.let(::File)?.takeIf { it.isFile && it.length() > 0 }
            if (file != null) {
                if (chunks.count(entry.date) == 0) chunks.replace(entry.date, readChunks(entry.date, file))
            } else {
                val count = chunks.count(entry.date)
                if (count == 0) continue
                if (!directory.isDirectory && !directory.mkdirs()) throw IOException("Cannot create image directory")
                val temporary = File.createTempFile("restore-", ".part", directory)
                try {
                    temporary.outputStream().use { output ->
                        for (part in 0 until count) {
                            val chunk = chunks.getPart(entry.date, part) ?: throw IOException("Missing image part")
                            output.write(chunk.bytes)
                        }
                    }
                    val target = File(directory, "${entry.date}.image")
                    if (!temporary.renameTo(target) && !target.isFile) throw IOException("Cannot restore image")
                    dao.setLocalImagePath(entry.date, target.absolutePath)
                } finally {
                    temporary.delete()
                }
            }
        }
    }
}
