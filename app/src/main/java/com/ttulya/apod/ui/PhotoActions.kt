package com.ttulya.apod.ui

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.MediaStore
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.FileProvider
import com.ttulya.apod.domain.ApodEntry
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

private data class DownloadedPhoto(val file: File, val mime: String)

private suspend fun downloadPhoto(context: Context, entry: ApodEntry, hd: Boolean): DownloadedPhoto = withContext(Dispatchers.IO) {
    val url = if (hd) entry.hdUrl ?: entry.url else entry.url
    require(url.startsWith("https://") || url.startsWith("http://"))
    val folder = File(context.cacheDir, "shared-images").apply { mkdirs() }
    if (!hd) {
        val local = entry.localImagePath?.let(::File)?.takeIf { it.isFile && it.length() > 0 }
        if (local != null) {
            val bounds = android.graphics.BitmapFactory.Options().apply { inJustDecodeBounds = true }
            android.graphics.BitmapFactory.decodeFile(local.absolutePath, bounds)
            val mime = bounds.outMimeType ?: "image/jpeg"
            val extension = when (mime) { "image/png" -> "png"; "image/webp" -> "webp"; else -> "jpg" }
            val copy = File(folder, "${entry.date}-sd.$extension")
            local.copyTo(copy, overwrite = true)
            return@withContext DownloadedPhoto(copy, mime)
        }
    }
    val connection = URL(url).openConnection() as HttpURLConnection
    connection.connectTimeout = 15_000
    connection.readTimeout = 30_000
    var temporary: File? = null
    try {
        check(connection.responseCode == 200)
        val mime = connection.contentType?.substringBefore(';')?.lowercase() ?: "image/jpeg"
        require(mime.startsWith("image/"))
        val extension = when (mime) { "image/png" -> "png"; "image/webp" -> "webp"; "image/gif" -> "gif"; else -> "jpg" }
        val target = File(folder, "${entry.date}-${if (hd) "hd" else "sd"}.$extension")
        val temp = File.createTempFile("photo-", ".part", folder)
        temporary = temp
        connection.inputStream.use { input -> temp.outputStream().use { output ->
            val buffer = ByteArray(8192)
            var total = 0L
            while (true) {
                val size = input.read(buffer)
                if (size < 0) break
                total += size
                check(total <= 100L * 1024 * 1024)
                output.write(buffer, 0, size)
            }
            check(total > 0)
        } }
        check(temp.renameTo(target) || (target.isFile && target.length() > 0))
        DownloadedPhoto(target, mime)
    } finally {
        temporary?.delete()
        connection.disconnect()
    }
}

@Composable
fun PhotoActions(entry: ApodEntry) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var zoom by remember { mutableStateOf(false) }
    var quality by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf("") }
    var shareAfterChoice by remember { mutableStateOf(false) }
    var legacyHd by remember { mutableStateOf(false) }
    val legacySave = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("image/*")) { uri ->
        if (uri != null) scope.launch {
            message = try {
                val photo = downloadPhoto(context, entry, legacyHd)
                withContext(Dispatchers.IO) { context.contentResolver.openOutputStream(uri)?.use { out -> photo.file.inputStream().use { it.copyTo(out) } } ?: error("write") }
                "Сохранено в галерею"
            } catch (_: Exception) { "Не удалось сохранить фото" }
        }
    }
    val execute: (Boolean, Boolean) -> Unit = { hd, share ->
        busy = true
        scope.launch {
            try {
                val photo = downloadPhoto(context, entry, hd)
                if (share) {
                    val uri = FileProvider.getUriForFile(context, "${context.packageName}.photos", photo.file)
                    val intent = Intent(Intent.ACTION_SEND).setType(photo.mime)
                        .putExtra(Intent.EXTRA_STREAM, uri)
                        .putExtra(Intent.EXTRA_TEXT, "${entry.title} · ${entry.date}\n${entry.url}")
                        .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    context.startActivity(Intent.createChooser(intent, null))
                } else if (Build.VERSION.SDK_INT >= 29) {
                    withContext(Dispatchers.IO) {
                        val values = ContentValues().apply {
                            put(MediaStore.Images.Media.DISPLAY_NAME, "NASA-${entry.date}.${photo.file.extension}")
                            put(MediaStore.Images.Media.MIME_TYPE, photo.mime)
                            put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/Atlas")
                            put(MediaStore.Images.Media.IS_PENDING, 1)
                        }
                        val resolver = context.contentResolver
                        val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values) ?: error("insert")
                        try {
                            resolver.openOutputStream(uri)?.use { out -> photo.file.inputStream().use { it.copyTo(out) } } ?: error("write")
                            resolver.update(uri, ContentValues().apply { put(MediaStore.Images.Media.IS_PENDING, 0) }, null, null)
                        } catch (e: Exception) { resolver.delete(uri, null, null); throw e }
                    }
                    message = "Сохранено в галерею"
                } else { legacyHd = hd; legacySave.launch("NASA-${entry.date}.${photo.file.extension}") }
            } catch (_: Exception) { message = "Не удалось загрузить фото. Проверьте интернет." }
            finally { busy = false }
        }
    }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (entry.mediaType == "image") {
            TextButton(onClick = { zoom = true }) { Text(tr("На весь экран")) }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(enabled = !busy, onClick = {
                    if (entry.hdUrl != null) { shareAfterChoice = false; quality = true }
                    else execute(false, false)
                }) { Text(tr("Сохранить фото")) }
                OutlinedButton(enabled = !busy, onClick = {
                    if (entry.hdUrl != null) { shareAfterChoice = true; quality = true }
                    else execute(false, true)
                }) { Text(tr("Поделиться")) }
            }
        } else TextButton(onClick = {
            context.startActivity(Intent(Intent.ACTION_SEND).setType("text/plain")
                .putExtra(Intent.EXTRA_TEXT, "${entry.title} · ${entry.date}\n${entry.url}").let { Intent.createChooser(it, null) })
        }) { Text(tr("Поделиться")) }
        if (busy) LinearProgressIndicator(Modifier.fillMaxWidth())
        if (message.isNotEmpty()) Text(tr(message), color = com.ttulya.apod.ui.theme.Atlas.mist)
    }
    if (quality) AlertDialog(onDismissRequest = { quality = false }, title = { Text(tr("Выбрать качество")) },
        text = { Column {
            TextButton(onClick = { quality = false; execute(false, shareAfterChoice) }) { Text("SD") }
            TextButton(onClick = { quality = false; execute(true, shareAfterChoice) }) { Text("HD") }
        } }, confirmButton = {}, dismissButton = { TextButton(onClick = { quality = false }) { Text(tr("Отмена")) } })
    if (zoom) {
        var scale by remember { mutableFloatStateOf(1f) }
        var x by remember { mutableFloatStateOf(0f) }
        var y by remember { mutableFloatStateOf(0f) }
        Dialog(onDismissRequest = { zoom = false }, properties = DialogProperties(usePlatformDefaultWidth = false)) {
            Box(Modifier.fillMaxSize().graphicsLayer { clip = true }) {
                ApodArtwork(entry, Modifier.fillMaxSize().pointerInput(Unit) {
                    detectTransformGestures { _, pan, zoomChange, _ ->
                        scale = (scale * zoomChange).coerceIn(1f, 5f)
                        val maxX = size.width * (scale - 1) / 2
                        val maxY = size.height * (scale - 1) / 2
                        x = (x + pan.x).coerceIn(-maxX, maxX)
                        y = (y + pan.y).coerceIn(-maxY, maxY)
                    }
                }.graphicsLayer { scaleX = scale; scaleY = scale; translationX = x; translationY = y }, scale = androidx.compose.ui.layout.ContentScale.Fit)
                TextButton(onClick = { zoom = false }, modifier = Modifier.padding(20.dp)) { Text("✕") }
            }
        }
    }
}
