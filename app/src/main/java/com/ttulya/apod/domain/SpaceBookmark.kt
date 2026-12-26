package com.ttulya.apod.domain

/** A saved event or space object whose text remains available offline. */
data class SpaceBookmark(
    val id: String,
    val kind: String,
    val title: String,
    val description: String,
    val sourceUrl: String? = null,
    val localImagePath: String? = null
)
