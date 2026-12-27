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

class RoomApodLocalSource(
    context: Context,
    private val database: ApodDatabase = ApodDatabase.get(context),
    private val imageCache: ImageFileCache = ImageFileCache(context.applicationContext)
) : ApodLocalSource {
    private val apodDao = database.apodDao()
    private val bookmarkDao = database.bookmarkDao()

    init {
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            OfflineGallery(context.applicationContext, apodDao).install()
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

    override suspend fun upsert(entry: ApodEntry) {
        apodDao.upsertPreservingSavedState(entry.toEntity())
        val savedPath = imageCache.cache(
            entry.copy(localImagePath = apodDao.getByDate(entry.date)?.localImagePath ?: entry.localImagePath)
        ) ?: return
        apodDao.setLocalImagePath(entry.date, savedPath)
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
}
