package com.ttulya.apod.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(entities = [ApodEntity::class, BookmarkEntity::class], version = 1, exportSchema = false)
abstract class ApodDatabase : RoomDatabase() {
    abstract fun apodDao(): ApodDao
    abstract fun bookmarkDao(): BookmarkDao

    companion object {
        @Volatile private var instance: ApodDatabase? = null

        fun get(context: Context): ApodDatabase = instance ?: synchronized(this) {
            instance ?: Room.databaseBuilder(
                context.applicationContext, ApodDatabase::class.java, "apod.db"
            ).build().also { instance = it }
        }
    }
}
