package com.ttulya.apod.local

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import android.content.Context
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

@RunWith(AndroidJUnit4::class)
class ApodDaoTest {
    private lateinit var database: ApodDatabase

    @Before fun openDatabase() {
        database = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext<Context>(), ApodDatabase::class.java
        ).build()
    }

    @After fun closeDatabase() = database.close()

    @Test fun refreshKeepsFavoriteAndCachedImage() = runBlocking {
        val dao = database.apodDao()
        val first = sample("2026-12-20")
        dao.upsertPreservingSavedState(first)
        dao.setFavorite(first.date, true)
        dao.setLocalImagePath(first.date, "/private/photo.image")

        dao.upsertPreservingSavedState(first.copy(title = "Updated by NASA"))

        val saved = dao.getByDate(first.date)!!
        assertEquals("Updated by NASA", saved.title)
        assertTrue(saved.isFavorite)
        assertEquals("/private/photo.image", saved.localImagePath)
        assertEquals(1, dao.observeArchive().first().size)
    }

    @Test fun archiveAndBookmarksAreAvailableWithoutNetwork() = runBlocking {
        val dao = database.apodDao()
        dao.upsertPreservingSavedState(sample("2026-12-19"))
        dao.upsertPreservingSavedState(sample("2026-12-20"))
        dao.setFavorite("2026-12-20", true)
        assertEquals(listOf("2026-12-20", "2026-12-19"), dao.observeArchive().first().map { it.date })
        assertEquals(listOf("2026-12-20"), dao.observeFavorites().first().map { it.date })

        val bookmarks = database.bookmarkDao()
        bookmarks.save(BookmarkEntity("moon", "object", "Луна", "Спутник Земли", null, null))
        assertEquals("Луна", bookmarks.observeBookmarks().first().single().title)
        bookmarks.remove("moon")
        assertTrue(bookmarks.observeBookmarks().first().isEmpty())
        assertFalse(dao.observeArchive().first().isEmpty())
    }

    @Test fun imageCanBeRestoredFromRoomWithoutNetwork() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val date = "2026-12-18"
        val source = File.createTempFile("apod-test-", ".jpg", context.cacheDir)
        val bytes = ByteArray(600_000) { (it % 251).toByte() }
        source.writeBytes(bytes)
        val archive = RoomImageArchive(context, database)
        try {
            database.apodDao().upsertPreservingSavedState(sample(date).copy(localImagePath = source.absolutePath))
            archive.reconcile()
            assertTrue(database.imageChunkDao().count(date) > 1)
            assertTrue(source.delete())
            archive.reconcile()
            val restored = File(database.apodDao().getByDate(date)!!.localImagePath!!)
            assertTrue(bytes.contentEquals(restored.readBytes()))
            restored.delete()
        } finally {
            source.delete()
        }
    }

    private fun sample(date: String) = ApodEntity(
        date, "Test image", "Description", "image", "https://example.com/photo.jpg",
        null, null, null, null
    )
}
