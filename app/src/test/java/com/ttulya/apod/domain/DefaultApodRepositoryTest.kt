package com.ttulya.apod.domain

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.CancellationException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DefaultApodRepositoryTest {
    @Test fun fetchedPhotoIsAvailableFromLocalArchive() = runBlocking {
        val local = FakeLocalSource()
        val repository = DefaultApodRepository(FakeRemoteSource(), local)

        assertTrue(repository.refreshToday().isSuccess)
        assertEquals("2026-12-20", repository.observeArchive().first().single().date)
    }

    @Test fun networkFailureDoesNotEraseSavedArchive() = runBlocking {
        val local = FakeLocalSource()
        local.upsert(sample)
        val repository = DefaultApodRepository(FakeRemoteSource(fail = true), local)

        assertFalse(repository.refreshToday().isSuccess)
        assertEquals(sample, repository.observeByDate(sample.date).first())
    }

    @Test fun archiveRemainsAvailableAfterNetworkReturns() = runBlocking {
        val local = FakeLocalSource()
        local.upsert(sample)
        val remote = FakeRemoteSource(fail = true)
        val repository = DefaultApodRepository(remote, local)

        assertFalse(repository.refreshToday().isSuccess)
        remote.fail = false
        assertTrue(repository.refreshToday().isSuccess)
        assertEquals(sample, repository.observeByDate(sample.date).first())
    }

    @Test fun refreshRethrowsCancellationInsteadOfTurningItIntoAnErrorResult() {
        val repository = DefaultApodRepository(
            FakeRemoteSource(failure = CancellationException("cancelled")), FakeLocalSource()
        )

        org.junit.Assert.assertThrows(CancellationException::class.java) {
            runBlocking { repository.refreshToday() }
        }
    }

    private class FakeRemoteSource(
        var fail: Boolean = false,
        private val failure: Exception? = null
    ) : ApodRemoteSource {
        override suspend fun fetchToday(): ApodEntry {
            failure?.let { throw it }
            if (fail) error("No network")
            return sample
        }

        override suspend fun fetchByDate(date: String): ApodEntry = sample
    }

    private class FakeLocalSource : ApodLocalSource {
        private val saved = MutableStateFlow<List<ApodEntry>>(emptyList())
        private val bookmarks = MutableStateFlow<List<SpaceBookmark>>(emptyList())

        override fun observeArchive(): Flow<List<ApodEntry>> = saved
        override fun observeByDate(date: String): Flow<ApodEntry?> =
            saved.map { entries -> entries.find { it.date == date } }
        override fun observeFavorites(): Flow<List<ApodEntry>> =
            saved.map { entries -> entries.filter { it.isFavorite } }
        override fun observeBookmarks(): Flow<List<SpaceBookmark>> = bookmarks
        override suspend fun upsert(entry: ApodEntry) {
            saved.value = saved.value.filterNot { it.date == entry.date } + entry
        }
        override suspend fun setFavorite(date: String, favorite: Boolean) {
            saved.value = saved.value.map { if (it.date == date) it.copy(isFavorite = favorite) else it }
        }
        override suspend fun saveBookmark(bookmark: SpaceBookmark) {
            bookmarks.value = bookmarks.value.filterNot { it.id == bookmark.id } + bookmark
        }
        override suspend fun removeBookmark(id: String) {
            bookmarks.value = bookmarks.value.filterNot { it.id == id }
        }
    }

    private companion object {
        val sample = ApodEntry(
            "2026-12-20", "Photo", "Explanation", "image", "https://example.com/photo.jpg"
        )
    }
}
