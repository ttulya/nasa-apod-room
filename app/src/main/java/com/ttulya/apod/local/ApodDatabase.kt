package com.ttulya.apod.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(entities = [ApodEntity::class, BookmarkEntity::class, ImageChunkEntity::class], version = 2, exportSchema = false)
abstract class ApodDatabase : RoomDatabase() {
    abstract fun apodDao(): ApodDao
    abstract fun bookmarkDao(): BookmarkDao
    abstract fun imageChunkDao(): ImageChunkDao

    companion object {
        @Volatile private var instance: ApodDatabase? = null

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("CREATE TABLE IF NOT EXISTS apod_image_chunks (date TEXT NOT NULL, part INTEGER NOT NULL, bytes BLOB NOT NULL, PRIMARY KEY(date, part))")
            }
        }

        fun get(context: Context): ApodDatabase = instance ?: synchronized(this) {
            instance ?: Room.databaseBuilder(
                context.applicationContext, ApodDatabase::class.java, "apod.db"
            ).addMigrations(MIGRATION_1_2).build().also { instance = it }
        }
    }
}
