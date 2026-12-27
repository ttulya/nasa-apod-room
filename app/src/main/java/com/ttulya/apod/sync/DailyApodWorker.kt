package com.ttulya.apod.sync

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.ttulya.apod.events.EventCatalog
import com.ttulya.apod.local.RoomApodLocalSource
import com.ttulya.apod.remote.ApodApiFactory
import java.io.IOException
import kotlinx.coroutines.flow.first
import retrofit2.HttpException

class DailyApodWorker(context: Context, parameters: WorkerParameters) :
    CoroutineWorker(context, parameters) {

    override suspend fun doWork(): Result {
        val result = try {
            val entry = ApodApiFactory.create().fetchToday()
            val local = RoomApodLocalSource(applicationContext)
            val alreadySaved = local.observeByDate(entry.date).first() != null
            local.upsert(entry)
            if (!alreadySaved) AppNotifier(applicationContext).showNewApod(entry.date, entry.title)
            Result.success()
        } catch (error: Exception) {
            if (SyncRetryPolicy.shouldRetry(error)) Result.retry() else Result.failure()
        }
        runCatching { EventCatalog.upcoming(applicationContext) }
            .onSuccess { EventReminderScheduler.schedule(applicationContext, it) }
        return result
    }
}

internal object SyncRetryPolicy {
    fun shouldRetry(error: Throwable): Boolean = when (error) {
        is IOException -> true
        is HttpException -> isTransientHttpStatus(error.code())
        else -> false
    }

    fun isTransientHttpStatus(code: Int): Boolean = code == 408 || code == 429 || code in 500..599
}
