package com.ttulya.apod.domain

import kotlinx.coroutines.flow.Flow

/**
 * Shared bridge between the network and Room implementations.
 * Keep feature-specific code in the remote/local/sync/ui packages.
 */
class DefaultApodRepository(
    private val remote: ApodRemoteSource,
    private val local: ApodLocalSource
) : ApodRepository {
    override fun observeArchive(): Flow<List<ApodEntry>> = local.observeArchive()

    override fun observeByDate(date: String): Flow<ApodEntry?> = local.observeByDate(date)

    override fun observeFavorites(): Flow<List<ApodEntry>> = local.observeFavorites()

    override fun observeBookmarks(): Flow<List<SpaceBookmark>> = local.observeBookmarks()

    override suspend fun refreshToday(): Result<Unit> = runCatching {
        local.upsert(remote.fetchToday())
    }

    override suspend fun refreshByDate(date: String): Result<Unit> = runCatching {
        local.upsert(remote.fetchByDate(date))
    }

    override suspend fun setFavorite(date: String, favorite: Boolean) = local.setFavorite(date, favorite)

    override suspend fun saveBookmark(bookmark: SpaceBookmark) = local.saveBookmark(bookmark)

    override suspend fun removeBookmark(id: String) = local.removeBookmark(id)
}
