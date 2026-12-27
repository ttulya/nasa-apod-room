package com.ttulya.apod.sync

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.ttulya.apod.domain.ApodEntry
import com.ttulya.apod.domain.ApodRepository
import com.ttulya.apod.domain.ApodRepositoryFactory
import com.ttulya.apod.events.EventCatalog
import java.io.IOException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.first
import retrofit2.HttpException

class DailyApodWorker(context: Context, parameters: WorkerParameters) :
    CoroutineWorker(context, parameters) {

    override suspend fun doWork(): Result {
        val notifier = AppNotifier(applicationContext)
        val sync = DailyApodSync(ApodRepositoryFactory.create(applicationContext)) { entry ->
            notifier.showNewApod(entry.date, entry.title)
        }
        val outcome = sync.run()
        try {
            EventReminderScheduler.schedule(applicationContext, EventCatalog.upcoming(applicationContext))
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            // Calendar reminders are independent of the APOD refresh.
        }
        return when (outcome) {
            SyncOutcome.SUCCESS -> Result.success()
            SyncOutcome.RETRY -> Result.retry()
            SyncOutcome.FAILURE -> Result.failure()
        }
    }
}

internal enum class SyncOutcome { SUCCESS, RETRY, FAILURE }

/** Runs the same repository refresh used by the UI and only announces new archive entries. */
internal class DailyApodSync(
    private val repository: ApodRepository,
    private val onNewEntry: (ApodEntry) -> Unit
) {
    suspend fun run(): SyncOutcome = try {
        val previousDates = repository.observeArchive().first().mapTo(mutableSetOf()) { it.date }
        repository.refreshToday().getOrThrow()
        val newEntry = repository.observeArchive().first().firstOrNull { it.date !in previousDates }
        if (newEntry != null) onNewEntry(newEntry)
        SyncOutcome.SUCCESS
    } catch (cancelled: CancellationException) {
        throw cancelled
    } catch (error: Exception) {
        if (SyncRetryPolicy.shouldRetry(error)) SyncOutcome.RETRY else SyncOutcome.FAILURE
    }
}

internal object SyncRetryPolicy {
    fun shouldRetry(error: Throwable): Boolean = when (error) {
        is com.ttulya.apod.local.ImageDownloadException -> isTransientHttpStatus(error.statusCode)
        is IOException -> true
        is HttpException -> isTransientHttpStatus(error.code())
        else -> false
    }

    fun isTransientHttpStatus(code: Int): Boolean = code == 408 || code == 429 || code in 500..599
}
