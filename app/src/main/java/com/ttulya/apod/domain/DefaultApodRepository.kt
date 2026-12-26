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

    override suspend fun refreshToday(): Result<Unit> = runCatching {
        local.upsert(remote.fetchToday())
    }
}
