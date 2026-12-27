package com.ttulya.apod.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface ApodDao {
    @Query("SELECT * FROM apod_entries")
    suspend fun listEntries(): List<ApodEntity>

    @Query("SELECT * FROM apod_entries ORDER BY date DESC")
    fun observeArchive(): Flow<List<ApodEntity>>

    @Query("SELECT * FROM apod_entries WHERE date = :date LIMIT 1")
    fun observeByDate(date: String): Flow<ApodEntity?>

    @Query("SELECT * FROM apod_entries WHERE date = :date LIMIT 1")
    suspend fun getByDate(date: String): ApodEntity?

    @Query("SELECT * FROM apod_entries WHERE isFavorite = 1 ORDER BY date DESC")
    fun observeFavorites(): Flow<List<ApodEntity>>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertIfMissing(entry: ApodEntity)

    @Query("""UPDATE apod_entries SET title = :title, explanation = :explanation,
        mediaType = :mediaType, url = :url, hdUrl = :hdUrl,
        thumbnailUrl = :thumbnailUrl, copyright = :copyright WHERE date = :date""")
    suspend fun updateRemoteFields(
        date: String, title: String, explanation: String, mediaType: String,
        url: String, hdUrl: String?, thumbnailUrl: String?, copyright: String?
    )

    @Transaction
    suspend fun upsertPreservingSavedState(entry: ApodEntity) {
        insertIfMissing(entry)
        updateRemoteFields(
            entry.date, entry.title, entry.explanation, entry.mediaType,
            entry.url, entry.hdUrl, entry.thumbnailUrl, entry.copyright
        )
    }

    @Query("UPDATE apod_entries SET localImagePath = :path WHERE date = :date")
    suspend fun setLocalImagePath(date: String, path: String)

    @Query("UPDATE apod_entries SET localImagePath = :path WHERE date = :date AND (localImagePath IS NULL OR localImagePath = '')")
    suspend fun fillMissingImagePath(date: String, path: String)

    @Query("UPDATE apod_entries SET isFavorite = :favorite WHERE date = :date")
    suspend fun setFavorite(date: String, favorite: Boolean)
}
