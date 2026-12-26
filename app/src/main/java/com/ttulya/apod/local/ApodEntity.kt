package com.ttulya.apod.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.ttulya.apod.domain.ApodEntry

@Entity(tableName = "apod_entries")
data class ApodEntity(
    @PrimaryKey val date: String,
    val title: String,
    val explanation: String,
    val mediaType: String,
    val url: String,
    val hdUrl: String?,
    val thumbnailUrl: String?,
    val copyright: String?,
    val localImagePath: String?,
    val isFavorite: Boolean = false
)

internal fun ApodEntity.toEntry() = ApodEntry(
    date = date,
    title = title,
    explanation = explanation,
    mediaType = mediaType,
    url = url,
    hdUrl = hdUrl,
    thumbnailUrl = thumbnailUrl,
    copyright = copyright,
    localImagePath = localImagePath,
    isFavorite = isFavorite
)

internal fun ApodEntry.toEntity() = ApodEntity(
    date = date,
    title = title,
    explanation = explanation,
    mediaType = mediaType,
    url = url,
    hdUrl = hdUrl,
    thumbnailUrl = thumbnailUrl,
    copyright = copyright,
    localImagePath = localImagePath,
    isFavorite = isFavorite
)
