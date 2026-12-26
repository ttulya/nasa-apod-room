package com.ttulya.apod.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.ttulya.apod.domain.ApodEntry
import com.ttulya.apod.domain.SpaceBookmark
import java.io.File
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import java.util.UUID

@Composable
fun TodayScreen(model: ApodViewModel, onOpen: (String) -> Unit) {
    val archive by model.archive.collectAsState()
    val refreshState by model.refreshState.collectAsState()
    val entry = archive.firstOrNull()

    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        ScreenHeading("NASA APOD", "Последний снимок NASA", "Дата снимка указана на карточке")
        when {
            entry == null && refreshState is RefreshState.Loading -> LoadingArtwork()
            entry == null && refreshState is RefreshState.Error -> MessageCard(
                "Не удалось получить снимок",
                (refreshState as RefreshState.Error).message,
                "Повторить",
                model::refresh
            )
            entry == null -> MessageCard(
                "Пока нет снимков",
                "Обновите страницу, чтобы получить фотографию дня от NASA.",
                "Обновить",
                model::refresh
            )
            else -> {
                if (refreshState is RefreshState.Error) {
                    OfflineNotice((refreshState as RefreshState.Error).message)
                }
                if (refreshState is RefreshState.Loading) {
                    Text("Проверяем новый снимок…", color = MaterialTheme.colorScheme.primary)
                }
                ApodHero(entry, onOpen = { onOpen(entry.date) })
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(onClick = { onOpen(entry.date) }, modifier = Modifier.weight(1f)) {
                        Text("Читать историю")
                    }
                    FavoriteButton(entry, model)
                }
                OutlinedButton(onClick = model::refresh, enabled = refreshState !is RefreshState.Loading) {
                    Text("Обновить снимок")
                }
            }
        }
    }
}

@Composable
fun ArchiveScreen(model: ApodViewModel, onOpen: (String) -> Unit) {
    val archive by model.archive.collectAsState()
    val refreshState by model.refreshState.collectAsState()
    var query by remember { mutableStateOf("") }
    val filtered = remember(archive, query) {
        archive.filter { it.title.contains(query, ignoreCase = true) || it.date.contains(query) }
    }

    Column(modifier = Modifier.fillMaxSize().padding(horizontal = 20.dp)) {
        Spacer(Modifier.height(20.dp))
        ScreenHeading("СОХРАНЕНО НА УСТРОЙСТВЕ", "Архив", "Открывайте материалы даже без интернета")
        Spacer(Modifier.height(18.dp))
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            modifier = Modifier.fillMaxWidth(),
            label = { Text("Поиск по дате или названию") },
            singleLine = true
        )
        Spacer(Modifier.height(14.dp))
        when {
            archive.isEmpty() && refreshState is RefreshState.Loading -> LoadingArtwork()
            archive.isEmpty() -> MessageCard(
                "Архив пуст",
                "Откройте «Сегодня» и загрузите снимок NASA. Он сохранится здесь.",
                null,
                null
            )
            filtered.isEmpty() -> MessageCard("Ничего не найдено", "Попробуйте другую дату или название.", null, null)
            else -> LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                items(filtered, key = { it.date }) { item ->
                    EntryRow(item, onClick = { onOpen(item.date) })
                }
                item { Spacer(Modifier.height(20.dp)) }
            }
        }
    }
}

@Composable
fun DetailScreen(model: ApodViewModel, date: String, onBack: () -> Unit) {
    val entryFlow = remember(model, date) { model.observeByDate(date) }
    val entry by entryFlow.collectAsState(initial = null)
    val uriHandler = LocalUriHandler.current

    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        TextButton(onClick = onBack) { Text("← Назад") }
        if (entry == null) {
            MessageCard("Запись не найдена", "Этого снимка пока нет в архиве.", null, null)
        } else {
            val item = entry!!
            ScreenHeading("ИСТОРИЯ СНИМКА", item.title, formatApodDate(item.date))
            ApodArtwork(item, Modifier.fillMaxWidth().height(300.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                MediaBadge(item)
                FavoriteButton(item, model)
            }
            if (item.mediaType == "video") {
                Button(onClick = { runCatching { uriHandler.openUri(item.url) } }) {
                    Text("Открыть видео NASA")
                }
            }
            Text(item.explanation, style = MaterialTheme.typography.bodyLarge, lineHeight = MaterialTheme.typography.bodyLarge.lineHeight)
            item.copyright?.let { Text("© $it", style = MaterialTheme.typography.bodySmall) }
            Spacer(Modifier.height(20.dp))
        }
    }
}

@Composable
fun FavoritesScreen(model: ApodViewModel, onOpen: (String) -> Unit) {
    val favorites by model.favorites.collectAsState()
    val bookmarks by model.bookmarks.collectAsState()
    var addDialog by remember { mutableStateOf(false) }
    Column(modifier = Modifier.fillMaxSize().padding(horizontal = 20.dp)) {
        Spacer(Modifier.height(20.dp))
        ScreenHeading("ВАША КОЛЛЕКЦИЯ", "Избранное", "Снимки и закладки под рукой")
        Spacer(Modifier.height(16.dp))
        OutlinedButton(onClick = { addDialog = true }) { Text("+ Добавить космический объект") }
        Spacer(Modifier.height(16.dp))
        if (favorites.isEmpty() && bookmarks.isEmpty()) {
            MessageCard("Здесь пока пусто", "Отметьте снимок сердцем или сохраните событие из календаря.", null, null)
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                if (favorites.isNotEmpty()) {
                    item { Text("Фотографии NASA", style = MaterialTheme.typography.titleMedium) }
                    items(favorites, key = { "photo:${it.date}" }) { item ->
                        EntryRow(item, onClick = { onOpen(item.date) })
                    }
                }
                if (bookmarks.isNotEmpty()) {
                    item { Text("События и объекты", style = MaterialTheme.typography.titleMedium) }
                    items(bookmarks, key = { "bookmark:${it.id}" }) { item ->
                        BookmarkRow(item, onRemove = { model.removeBookmark(item.id) })
                    }
                }
                item { Spacer(Modifier.height(20.dp)) }
            }
        }
    }
    if (addDialog) {
        AddBookmarkDialog(
            onDismiss = { addDialog = false },
            onSave = { title, description ->
                model.saveBookmark(SpaceBookmark(UUID.randomUUID().toString(), "object", title, description))
                addDialog = false
            }
        )
    }
}

@Composable
private fun ScreenHeading(kicker: String, title: String, subtitle: String) {
    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Text(kicker, color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelMedium)
        Text(title, style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Bold)
        Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun ApodHero(entry: ApodEntry, onOpen: () -> Unit) {
    Card(modifier = Modifier.fillMaxWidth().clickable(onClick = onOpen), shape = RoundedCornerShape(24.dp)) {
        Column {
            ApodArtwork(entry, Modifier.fillMaxWidth().height(310.dp))
            Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(formatApodDate(entry.date), color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelLarge)
                Text(entry.title, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold)
                Text(entry.explanation, maxLines = 3, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}

@Composable
private fun EntryRow(entry: ApodEntry, onClick: () -> Unit) {
    Card(modifier = Modifier.fillMaxWidth().clickable(onClick = onClick)) {
        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            ApodArtwork(entry, Modifier.size(92.dp))
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Text(formatApodDate(entry.date), color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelSmall)
                Text(entry.title, maxLines = 2, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.titleMedium)
                Text(if (entry.mediaType == "video") "Видео" else "Фото", style = MaterialTheme.typography.bodySmall)
            }
            if (entry.isFavorite) Text("♥", color = MaterialTheme.colorScheme.primary)
        }
    }
}

@Composable
private fun ApodArtwork(entry: ApodEntry, modifier: Modifier = Modifier) {
    val imagePath = entry.localImagePath?.let(::File)?.takeIf { it.isFile } 
    val model = imagePath ?: if (entry.mediaType == "video") entry.thumbnailUrl else entry.url
    var imageError by remember(model) { mutableStateOf(false) }
    Box(
        modifier = modifier.background(
            Brush.linearGradient(listOf(Color(0xFF252D52), Color(0xFF11172C))),
            RoundedCornerShape(18.dp)
        ),
        contentAlignment = Alignment.Center
    ) {
        if (model != null) {
            AsyncImage(
                model = model,
                contentDescription = entry.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
                onSuccess = { imageError = false },
                onError = { imageError = true }
            )
        }
        if (model == null || imageError) {
            Text(if (entry.mediaType == "video") "▶ Видео NASA" else "✦ Снимок недоступен", color = Color.White)
        } else if (entry.mediaType == "video") {
            Surface(color = Color.Black.copy(alpha = 0.65f), shape = RoundedCornerShape(14.dp)) {
                Text("▶ Видео", modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp), color = Color.White)
            }
        }
    }
}

@Composable
private fun FavoriteButton(entry: ApodEntry, model: ApodViewModel) {
    FilledTonalButton(onClick = { model.setFavorite(entry.date, !entry.isFavorite) }) {
        Text(if (entry.isFavorite) "♥ Сохранено" else "♡ В избранное")
    }
}

@Composable
private fun MediaBadge(entry: ApodEntry) {
    Surface(color = MaterialTheme.colorScheme.secondaryContainer, shape = RoundedCornerShape(12.dp)) {
        Text(
            if (entry.mediaType == "video") "ВИДЕО" else "ФОТО",
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
            style = MaterialTheme.typography.labelSmall
        )
    }
}

@Composable
private fun LoadingArtwork() {
    Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(24.dp)) {
        Column {
            Box(
                Modifier.fillMaxWidth().height(310.dp)
                    .background(Brush.linearGradient(listOf(Color(0xFF30385F), Color(0xFF151B33)))),
                contentAlignment = Alignment.Center
            ) { Text("✦", style = MaterialTheme.typography.headlineLarge, color = Color.White) }
            Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Загружаем снимок NASA…", style = MaterialTheme.typography.titleMedium)
                Text("Скоро здесь появятся изображение и история.", style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}

@Composable
private fun MessageCard(title: String, message: String, buttonText: String?, onClick: (() -> Unit)?) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(title, style = MaterialTheme.typography.titleLarge)
            Text(message, style = MaterialTheme.typography.bodyMedium)
            if (buttonText != null && onClick != null) Button(onClick = onClick) { Text(buttonText) }
        }
    }
}

@Composable
private fun OfflineNotice(message: String) {
    Surface(color = MaterialTheme.colorScheme.secondaryContainer, shape = RoundedCornerShape(14.dp)) {
        Text(message, modifier = Modifier.padding(14.dp), style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
private fun BookmarkRow(bookmark: SpaceBookmark, onRemove: () -> Unit) {
    val uriHandler = LocalUriHandler.current
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(if (bookmark.kind == "event") "СОБЫТИЕ" else "ОБЪЕКТ", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
            Text(bookmark.title, style = MaterialTheme.typography.titleMedium)
            Text(bookmark.description, maxLines = 4, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodyMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                bookmark.sourceUrl?.let { url ->
                    TextButton(onClick = { runCatching { uriHandler.openUri(url) } }) { Text("Источник") }
                }
                TextButton(onClick = onRemove) { Text("Убрать") }
            }
        }
    }
}

@Composable
private fun AddBookmarkDialog(onDismiss: () -> Unit, onSave: (String, String) -> Unit) {
    var title by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Космический объект") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(title, { title = it }, label = { Text("Название") }, singleLine = true)
                OutlinedTextField(description, { description = it }, label = { Text("Описание") }, minLines = 3)
            }
        },
        confirmButton = {
            TextButton(onClick = { onSave(title.trim(), description.trim()) }, enabled = title.isNotBlank()) {
                Text("Сохранить")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Отмена") } }
    )
}

private fun formatApodDate(value: String): String = runCatching {
    LocalDate.parse(value).format(DateTimeFormatter.ofPattern("d MMMM yyyy", Locale.forLanguageTag("ru-RU")))
}.getOrDefault(value)
