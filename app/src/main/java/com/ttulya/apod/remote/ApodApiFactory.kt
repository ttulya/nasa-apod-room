package com.ttulya.apod.remote

import com.ttulya.apod.BuildConfig
import com.ttulya.apod.domain.ApodRemoteSource
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import okhttp3.OkHttpClient
import java.util.concurrent.TimeUnit

/** One API client shared by the app and the home-screen widget. */
object ApodApiFactory {
    private val source: ApodRemoteSource by lazy {
        val client = OkHttpClient.Builder()
            .connectTimeout(8, TimeUnit.SECONDS)
            .readTimeout(12, TimeUnit.SECONDS)
            .build()
        val retrofit = Retrofit.Builder()
            .baseUrl("https://science.nasa.gov/")
            .client(client)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
        val api = RetrofitApodRemoteSource(
            service = retrofit.create(ApodService::class.java),
            apiKey = BuildConfig.NASA_API_KEY
        )
        val pages = Retrofit.Builder()
            .baseUrl("https://science.nasa.gov/")
            .client(client)
            .build()
            .create(NasaSciencePages::class.java)
        FallbackApodRemoteSource(api, NasaScienceApod(pages))
    }

    fun create(): ApodRemoteSource = source
}
