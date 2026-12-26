package com.ttulya.apod.remote

import com.ttulya.apod.BuildConfig
import com.ttulya.apod.domain.ApodRemoteSource
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

/** One API client shared by the app and the home-screen widget. */
object ApodApiFactory {
    private val source: ApodRemoteSource by lazy {
        val retrofit = Retrofit.Builder()
            .baseUrl("https://api.nasa.gov/")
            .addConverterFactory(GsonConverterFactory.create())
            .build()
        RetrofitApodRemoteSource(
            service = retrofit.create(ApodService::class.java),
            apiKey = BuildConfig.NASA_API_KEY
        )
    }

    fun create(): ApodRemoteSource = source
}
