package com.ttulya.apod.local

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction

// Keep each row below Android's CursorWindow size limit.
@Entity(tableName = "apod_image_chunks", primaryKeys = ["date", "part"])
data class ImageChunkEntity(val date: String, val part: Int, val bytes: ByteArray)

@Dao
abstract class ImageChunkDao {
    @Insert
    protected abstract suspend fun insertChunks(chunks: List<ImageChunkEntity>)

    @Query("DELETE FROM apod_image_chunks WHERE date = :date")
    protected abstract suspend fun clearChunks(date: String)

    @Query("SELECT COUNT(*) FROM apod_image_chunks WHERE date = :date")
    abstract suspend fun count(date: String): Int

    @Query("SELECT * FROM apod_image_chunks WHERE date = :date AND part = :part")
    abstract suspend fun getPart(date: String, part: Int): ImageChunkEntity?

    @Transaction
    open suspend fun replace(date: String, chunks: List<ImageChunkEntity>) {
        require(chunks.isNotEmpty() && chunks.all { it.date == date })
        clearChunks(date)
        insertChunks(chunks)
    }
}
