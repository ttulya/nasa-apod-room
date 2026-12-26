package com.ttulya.apod.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.ttulya.apod.domain.SpaceBookmark

@Entity(tableName = "space_bookmarks")
data class BookmarkEntity(
    @PrimaryKey val id: String,
    val kind: String,
    val title: String,
    val description: String,
    val sourceUrl: String?,
    val localImagePath: String?
)

internal fun BookmarkEntity.toBookmark() = SpaceBookmark(
    id = id,
    kind = kind,
    title = title,
    description = description,
    sourceUrl = sourceUrl,
    localImagePath = localImagePath
)

internal fun SpaceBookmark.toEntity() = BookmarkEntity(
    id = id,
    kind = kind,
    title = title,
    description = description,
    sourceUrl = sourceUrl,
    localImagePath = localImagePath
)
