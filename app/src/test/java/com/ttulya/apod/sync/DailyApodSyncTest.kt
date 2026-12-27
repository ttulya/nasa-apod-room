package com.ttulya.apod.sync

import com.ttulya.apod.domain.ApodEntry
import com.ttulya.apod.domain.ApodLocalSource
import com.ttulya.apod.domain.ApodRemoteSource
import com.ttulya.apod.domain.DefaultApodRepository
import com.ttulya.apod.domain.SpaceBookmark
import com.ttulya.apod.local.ImageDownloadException
import java.io.IOException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DailyApodSyncTest {
    private val old = ApodEntry("2026-12-20", "Old", "Description", "image", "https://example.org/old")
    private val fresh = old.copy(date = "2026-12-21", title = "New")

    @Test fun successfulRefreshAddsToArchiveAndAnnouncesOnlyOnce() = runBlocking {
        val local = FakeLocal(old)
        val announced = mutableListOf<ApodEntry>()
        val sync = DailyApodSync(DefaultApodRepository(FakeRemote { fresh }, local)) { announced += it }

        assertEquals(SyncOutcome.SUCCESS, sync.run())
        assertEquals(listOf(fresh, old), local.entries.value)
        assertEquals(SyncOutcome.SUCCESS, sync.run())
        assertEquals(listOf(fresh), announced)
    }

    @Test fun offlineFailurePreservesArchiveAndCanSucceedOnRetry() = runBlocking {
        val local = FakeLocal(old)
        var offline = true
        val sync = DailyApodSync(DefaultApodRepository(FakeRemote {
            if (offline) throw IOException("offline")
            fresh
        }, local)) { }

        assertEquals(SyncOutcome.RETRY, sync.run())
        assertEquals(listOf(old), local.entries.value)
        offline = false
        assertEquals(SyncOutcome.SUCCESS, sync.run())
        assertEquals(listOf(fresh, old), local.entries.value)
    }

    @Test fun imageFailuresRetryWithoutDeletingExistingEntries() = runBlocking {
        val local = FakeLocal(old).apply { imageFailure = ImageDownloadException(503) }
        val sync = DailyApodSync(DefaultApodRepository(FakeRemote { fresh }, local)) { }
        assertEquals(SyncOutcome.RETRY, sync.run())
        assertTrue(old in local.entries.value)
        local.imageFailure = null
        assertEquals(SyncOutcome.SUCCESS, sync.run())
        assertFalse(SyncRetryPolicy.shouldRetry(ImageDownloadException(404)))
        assertTrue(SyncRetryPolicy.shouldRetry(ImageDownloadException(429)))
    }

    @Test fun cancellationPropagates() = runBlocking {
        val sync = DailyApodSync(DefaultApodRepository(FakeRemote {
            throw CancellationException("stopped")
        }, FakeLocal(old))) { }
        var cancelled = false
        try {
            sync.run()
        } catch (_: CancellationException) {
            cancelled = true
        }
        assertTrue(cancelled)
    }

    private class FakeRemote(private val fetch: () -> ApodEntry) : ApodRemoteSource {
        override suspend fun fetchToday() = fetch()
        override suspend fun fetchByDate(date: String) = fetch()
    }

    private class FakeLocal(initial: ApodEntry) : ApodLocalSource {
        val entries = MutableStateFlow(listOf(initial))
        var imageFailure: IOException? = null
        override fun observeArchive(): Flow<List<ApodEntry>> = entries
        override fun observeByDate(date: String): Flow<ApodEntry?> =
            entries.map { list -> list.find { it.date == date } }
        override fun observeFavorites(): Flow<List<ApodEntry>> = entries.map { it.filter(ApodEntry::isFavorite) }
        override fun observeBookmarks(): Flow<List<SpaceBookmark>> = MutableStateFlow(emptyList())
        override suspend fun upsert(entry: ApodEntry) {
            entries.value = (entries.value.filterNot { it.date == entry.date } + entry).sortedByDescending { it.date }
            imageFailure?.let { throw it }
        }
        override suspend fun setFavorite(date: String, favorite: Boolean) = Unit
        override suspend fun saveBookmark(bookmark: SpaceBookmark) = Unit
        override suspend fun removeBookmark(id: String) = Unit
    }
}
