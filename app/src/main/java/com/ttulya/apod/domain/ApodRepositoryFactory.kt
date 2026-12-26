package com.ttulya.apod.domain

import android.content.Context
import com.ttulya.apod.local.RoomApodLocalSource
import com.ttulya.apod.remote.ApodApiFactory

object ApodRepositoryFactory {
    fun create(context: Context): ApodRepository = DefaultApodRepository(
        remote = ApodApiFactory.create(),
        local = RoomApodLocalSource(context.applicationContext)
    )
}
