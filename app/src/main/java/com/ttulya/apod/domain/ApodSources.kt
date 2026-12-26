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
    suspend fun upsert(entry: ApodEntry)
}

/** Айзада's Worker and Айжан's UI will use this repository. */
interface ApodRepository {
    fun observeArchive(): Flow<List<ApodEntry>>
    fun observeByDate(date: String): Flow<ApodEntry?>
    suspend fun refreshToday(): Result<Unit>
}
