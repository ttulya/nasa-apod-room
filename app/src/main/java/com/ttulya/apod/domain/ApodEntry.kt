package com.ttulya.apod.domain

/**
 * Shared app model. date uses ISO format yyyy-MM-dd.
 * A video entry may not have an image URL; handle mediaType before displaying media.
 */
data class ApodEntry(
    val date: String,
    val title: String,
    val explanation: String,
    val mediaType: String,
    val url: String,
    val hdUrl: String? = null,
    val thumbnailUrl: String? = null,
    val copyright: String? = null,
    val localImagePath: String? = null,
    val isFavorite: Boolean = false
)
