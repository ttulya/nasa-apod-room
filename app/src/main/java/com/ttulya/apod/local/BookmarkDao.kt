package com.ttulya.apod.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface BookmarkDao {
    @Query("SELECT * FROM space_bookmarks ORDER BY title COLLATE NOCASE")
    fun observeBookmarks(): Flow<List<BookmarkEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun save(bookmark: BookmarkEntity)

    @Query("DELETE FROM space_bookmarks WHERE id = :id")
    suspend fun remove(id: String)
}
