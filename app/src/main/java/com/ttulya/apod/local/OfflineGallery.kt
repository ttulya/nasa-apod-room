package com.ttulya.apod.local

import android.content.Context
import java.io.File
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/** Archival editions of APOD bundled with the app. Dates are publication dates. */
internal class OfflineGallery(private val context: Context, private val dao: ApodDao) {
    private val mutex = Mutex()
    private var installed = false

    suspend fun install() = mutex.withLock {
        if (installed) return@withLock
        withContext(Dispatchers.IO) {
            val directory = File(context.filesDir, "apod-gallery")
            if (!directory.isDirectory && !directory.mkdirs()) return@withContext
            for (photo in photos) {
                val name = photo.date.substring(2).replace("-", "") + ".jpg"
                val target = File(directory, name)
                if (target.length() == 0L) {
                    val temp = File.createTempFile("gallery", ".tmp", directory)
                    try {
                        context.assets.open("atlas/$name").use { input ->
                            temp.outputStream().use { output -> input.copyTo(output) }
                        }
                        if (!temp.renameTo(target) && !target.isFile) throw IOException("Cannot store $name")
                    } finally {
                        temp.delete()
                    }
                }
                dao.insertIfMissing(
                    ApodEntity(
                        date = photo.date, title = photo.title, explanation = photo.description,
                        mediaType = "image", url = photo.imageUrl, hdUrl = null, thumbnailUrl = null,
                        copyright = photo.credit, localImagePath = target.absolutePath
                    )
                )
                dao.fillMissingImagePath(photo.date, target.absolutePath)
            }
            installed = true
        }
    }

    private data class Photo(
        val date: String, val title: String, val description: String,
        val imageUrl: String, val credit: String
    )

    private companion object {
        const val BASE = "https://assets.science.nasa.gov/dynamicimage/assets/science/cds/apod/apod/2022/"
        const val WEBB = "NASA, ESA, CSA, STScI"
        val photos = listOf(
            Photo(
                "2022-09-05", "Космические утёсы",
                "За рыжим гребнем в созвездии Киля рождаются звёзды. Свет и ветер молодых светил размывают облако газа и пыли. Инфракрасная камера «Джеймса Уэбба» показывает звёзды, скрытые в его толще. До этой области около 7600 световых лет.",
                BASE + "september/CarinaCliffs_Webb_2000.jpg", WEBB
            ),
            Photo(
                "2022-07-14", "Южное Кольцо",
                "Волнистые оболочки вокруг центра туманности NGC 3132 — следы вещества, сброшенного умирающей звездой. На снимке в ближнем инфракрасном свете сквозь газ можно различить далёкие галактики.",
                BASE + "july/STScI-WebbSouthernRing.png", "$WEBB, NIRCam"
            ),
            Photo(
                "2022-07-13", "Тысячи галактик",
                "На первом снимке глубокого поля «Джеймса Уэбба» видно скопление SMACS 0723. Его масса искривляет путь света от ещё более далёких галактик. Их изображения вытянуты в тонкие дуги вокруг центра скопления.",
                BASE + "july/STScI-SMACS0723_webb.png", "$WEBB, NIRCam"
            )
        )
    }
}
