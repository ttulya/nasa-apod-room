package com.ttulya.apod.local

import android.content.Context
import com.ttulya.apod.domain.ApodEntry
import com.ttulya.apod.domain.ApodLocalSource
import com.ttulya.apod.domain.SpaceBookmark
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import androidx.room.withTransaction

class RoomApodLocalSource(
    context: Context,
    private val database: ApodDatabase = ApodDatabase.get(context),
    private val imageCache: ImageFileCache = ImageFileCache(context.applicationContext)
) : ApodLocalSource {
    private val apodDao = database.apodDao()
    private val bookmarkDao = database.bookmarkDao()
    private val appContext = context.applicationContext
    private val imageArchive = RoomImageArchive(appContext, database)

    init {
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            writeMutex.withLock {
                try {
                    OfflineGallery(appContext, apodDao).install()
                    imageArchive.reconcile()
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (_: java.io.IOException) {
                    // Keep the archive intact; a later launch can retry importing files.
                }
            }
        }
    }

    override fun observeArchive(): Flow<List<ApodEntry>> =
        apodDao.observeArchive().map { entries -> entries.map(ApodEntity::toEntry) }

    override fun observeByDate(date: String): Flow<ApodEntry?> =
        apodDao.observeByDate(date).map { it?.toEntry() }

    override fun observeFavorites(): Flow<List<ApodEntry>> =
        apodDao.observeFavorites().map { entries -> entries.map(ApodEntity::toEntry) }

    override fun observeBookmarks(): Flow<List<SpaceBookmark>> =
        bookmarkDao.observeBookmarks().map { entries -> entries.map(BookmarkEntity::toBookmark) }

    override suspend fun upsert(entry: ApodEntry) = writeMutex.withLock {
        val previous = apodDao.getByDate(entry.date)
        // A failed download must leave any existing record and image untouched.
        val savedPath = imageCache.cache(entry.copy(localImagePath = previous?.localImagePath ?: entry.localImagePath))
        val parts = if (savedPath != null && database.imageChunkDao().count(entry.date) == 0)
            imageArchive.readChunks(entry.date, java.io.File(savedPath)) else null
        database.withTransaction {
            apodDao.upsertPreservingSavedState(entry.copy(localImagePath = savedPath).toEntity())
            if (savedPath != null) apodDao.setLocalImagePath(entry.date, savedPath)
            if (parts != null) database.imageChunkDao().replace(entry.date, parts)
            Unit
        }
    }

    override suspend fun setFavorite(date: String, favorite: Boolean) {
        apodDao.setFavorite(date, favorite)
    }

    override suspend fun saveBookmark(bookmark: SpaceBookmark) {
        require(bookmark.id.isNotBlank() && bookmark.title.isNotBlank())
        bookmarkDao.save(bookmark.toEntity())
    }

    override suspend fun removeBookmark(id: String) {
        bookmarkDao.remove(id)
    }

    private companion object {
        val writeMutex = Mutex()
    }
}
