package com.ttulya.apod.domain

import kotlinx.coroutines.flow.Flow

/** Толеугул: implement with NASA APOD + Retrofit. */
interface ApodRemoteSource {
    suspend fun fetchToday(): ApodEntry
    suspend fun fetchByDate(date: String): ApodEntry
}

/** Балжан: implement with Room and local image files. */
interface ApodLocalSource {
    fun observeArchive(): Flow<List<ApodEntry>>
    fun observeByDate(date: String): Flow<ApodEntry?>
    fun observeFavorites(): Flow<List<ApodEntry>>
    fun observeBookmarks(): Flow<List<SpaceBookmark>>
    suspend fun upsert(entry: ApodEntry)
    suspend fun setFavorite(date: String, favorite: Boolean)
    suspend fun saveBookmark(bookmark: SpaceBookmark)
    suspend fun removeBookmark(id: String)
}

/** Айзада's Worker and Айжан's UI will use this repository. */
interface ApodRepository {
    fun observeArchive(): Flow<List<ApodEntry>>
    fun observeByDate(date: String): Flow<ApodEntry?>
    fun observeFavorites(): Flow<List<ApodEntry>>
    fun observeBookmarks(): Flow<List<SpaceBookmark>>
    suspend fun refreshToday(): Result<Unit>
    suspend fun refreshByDate(date: String): Result<Unit>
    suspend fun setFavorite(date: String, favorite: Boolean)
    suspend fun saveBookmark(bookmark: SpaceBookmark)
    suspend fun removeBookmark(id: String)
}
