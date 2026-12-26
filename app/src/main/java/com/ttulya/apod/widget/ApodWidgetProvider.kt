package com.ttulya.apod.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.view.View
import android.widget.RemoteViews
import com.ttulya.apod.MainActivity
import com.ttulya.apod.R
import com.ttulya.apod.remote.ApodApiFactory
import java.io.ByteArrayOutputStream
import java.io.File
import java.net.URL
import java.time.LocalDate
import java.time.ZoneId
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeout

class ApodWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                ids.forEach {
                    WidgetStore.advanceScheduledYear(context, it, nasaToday())
                    update(context.applicationContext, manager, it)
                }
            } finally {
                pending.finish()
            }
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action !in setOf(ACTION_PREV, ACTION_NEXT, ACTION_REFRESH)) {
            super.onReceive(context, intent)
            return
        }
        val id = intent.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID)
        if (id == AppWidgetManager.INVALID_APPWIDGET_ID) return
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val today = nasaToday()
                val selection = WidgetStore.load(context, id, today)
                val nextYear = when (intent.action) {
                    ACTION_PREV -> availableApodDate(selection.month, selection.day, selection.year - 1, -1, today)?.year
                    ACTION_NEXT -> availableApodDate(selection.month, selection.day, selection.year + 1, 1, today)?.year
                    else -> null
                }
                if (nextYear != null) WidgetStore.saveYear(context, id, nextYear)
                update(context.applicationContext, AppWidgetManager.getInstance(context), id)
            } finally {
                pending.finish()
            }
        }
    }

    override fun onDeleted(context: Context, ids: IntArray) {
        ids.forEach { WidgetStore.delete(context, it) }
    }

    companion object {
        private const val ACTION_PREV = "com.ttulya.apod.widget.PREV"
        private const val ACTION_NEXT = "com.ttulya.apod.widget.NEXT"
        private const val ACTION_REFRESH = "com.ttulya.apod.widget.REFRESH"

        fun refresh(context: Context, id: Int) {
            CoroutineScope(Dispatchers.IO).launch {
                update(context.applicationContext, AppWidgetManager.getInstance(context), id)
            }
        }

        fun refreshAll(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, ApodWidgetProvider::class.java))
            ids.forEach { refresh(context, it) }
        }

        private fun nasaToday(): LocalDate = LocalDate.now(ZoneId.of("America/New_York"))

        private suspend fun update(context: Context, manager: AppWidgetManager, id: Int) {
            val today = nasaToday()
            val selection = WidgetStore.load(context, id, today)
            val date = availableApodDate(selection.month, selection.day, selection.year, -1, today)
            val views = RemoteViews(context.packageName, R.layout.apod_widget)
            views.setOnClickPendingIntent(R.id.widget_prev, broadcastIntent(context, id, ACTION_PREV))
            views.setOnClickPendingIntent(R.id.widget_next, broadcastIntent(context, id, ACTION_NEXT))
            views.setOnClickPendingIntent(R.id.widget_refresh, broadcastIntent(context, id, ACTION_REFRESH))
            views.setOnClickPendingIntent(R.id.widget_settings, settingsIntent(context, id))
            views.setOnClickPendingIntent(R.id.widget_image, PendingIntent.getActivity(
                context, id, Intent(context, MainActivity::class.java),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            ))
            views.setTextViewText(R.id.widget_date, date?.toString() ?: context.getString(R.string.widget_no_date))
            views.setTextViewText(R.id.widget_title, context.getString(R.string.widget_loading))
            views.setTextViewText(R.id.widget_status, context.getString(R.string.widget_tap_arrows))
            manager.updateAppWidget(id, views)

            if (date == null) return
            try {
                val entry = withTimeout(8_000) { ApodApiFactory.create().fetchByDate(date.toString()) }
                views.setTextViewText(R.id.widget_title, entry.title)
                val imageUrl = if (entry.mediaType == "image") entry.url else entry.thumbnailUrl
                val bitmap = imageUrl?.let { withTimeout(6_000) { downloadBitmap(it) } }
                if (bitmap != null) {
                    views.setImageViewBitmap(R.id.widget_image, bitmap)
                    views.setViewVisibility(R.id.widget_image, View.VISIBLE)
                    cacheImage(context, date, bitmap)
                } else {
                    views.setViewVisibility(R.id.widget_image, View.GONE)
                }
                views.setTextViewText(R.id.widget_status,
                    if (entry.mediaType == "image") context.getString(R.string.widget_nasa_credit)
                    else context.getString(R.string.widget_video))
            } catch (_: Exception) {
                val cached = cachedImage(context, date)
                if (cached != null) {
                    views.setImageViewBitmap(R.id.widget_image, cached)
                    views.setViewVisibility(R.id.widget_image, View.VISIBLE)
                    views.setTextViewText(R.id.widget_status, context.getString(R.string.widget_offline))
                } else {
                    views.setViewVisibility(R.id.widget_image, View.GONE)
                    views.setTextViewText(R.id.widget_title, context.getString(R.string.widget_unavailable))
                    views.setTextViewText(R.id.widget_status, context.getString(R.string.widget_retry))
                }
            }
            manager.updateAppWidget(id, views)
        }

        private fun broadcastIntent(context: Context, id: Int, actionName: String): PendingIntent {
            val intent = Intent(context, ApodWidgetProvider::class.java).apply {
                action = actionName
                data = Uri.parse("apod-widget://$id/$actionName")
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id)
            }
            return PendingIntent.getBroadcast(context, 0, intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        }

        private fun settingsIntent(context: Context, id: Int): PendingIntent {
            val intent = Intent(context, WidgetConfigActivity::class.java).apply {
                data = Uri.parse("apod-widget://$id/settings")
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id)
            }
            return PendingIntent.getActivity(context, id, intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        }

        private fun downloadBitmap(url: String): Bitmap? {
            val connection = URL(url).openConnection().apply {
                connectTimeout = 3_000
                readTimeout = 3_000
            }
            val data = ByteArrayOutputStream()
            connection.getInputStream().use { input ->
                val buffer = ByteArray(8192)
                while (true) {
                    val count = input.read(buffer)
                    if (count < 0) break
                    if (data.size() + count > 8_000_000) return null
                    data.write(buffer, 0, count)
                }
            }
            val bytes = data.toByteArray()
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
            var sample = 1
            while (bounds.outWidth / sample > 640 || bounds.outHeight / sample > 480) sample *= 2
            val bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size,
                BitmapFactory.Options().apply { inSampleSize = sample }) ?: return null
            return Bitmap.createScaledBitmap(bitmap, 500, 300, true).also {
                if (it !== bitmap) bitmap.recycle()
            }
        }

        private fun imageFile(context: Context, date: LocalDate): File =
            File(File(context.filesDir, "widget_images").apply { mkdirs() }, "$date.jpg")

        private fun cacheImage(context: Context, date: LocalDate, bitmap: Bitmap) {
            imageFile(context, date).outputStream().use { bitmap.compress(Bitmap.CompressFormat.JPEG, 85, it) }
        }

        private fun cachedImage(context: Context, date: LocalDate): Bitmap? =
            imageFile(context, date).takeIf { it.exists() }?.let { BitmapFactory.decodeFile(it.path) }
    }
}
