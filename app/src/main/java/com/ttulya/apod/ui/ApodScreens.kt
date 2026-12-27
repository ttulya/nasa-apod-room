package com.ttulya.apod.ui

import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.ui.draw.clip
import com.ttulya.apod.ui.theme.Atlas
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Brush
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
fun ArchiveScreen(model: ApodViewModel, onOpen: (String) -> Unit) {
    val archive by model.archive.collectAsState()
    val refreshState by model.refreshState.collectAsState()
    var query by remember { mutableStateOf("") }
    var historyMode by rememberSaveable { mutableStateOf(false) }
    var timelineMode by rememberSaveable { mutableStateOf(false) }
    var year by rememberSaveable { mutableIntStateOf(0) }
    var month by rememberSaveable { mutableIntStateOf(0) }
    var media by rememberSaveable { mutableStateOf("all") }
    var offline by rememberSaveable { mutableStateOf(false) }
    if (timelineMode) {
        TimelineScreen(model, onOpen) { timelineMode = false }
        return
    }
    if (historyMode) {
        DayInHistoryScreen(model, onOpen) { historyMode = false }
        return
    }
    val filtered = remember(archive, query, year, month, media, offline) {
        archive.filter { entry ->
            val date = runCatching { LocalDate.parse(entry.date) }.getOrNull()
            (entry.title.contains(query, ignoreCase = true) || entry.date.contains(query)) &&
                (year == 0 || date?.year == year) && (month == 0 || date?.monthValue == month) &&
                (media == "all" || entry.mediaType == media) &&
                (!offline || entry.localImagePath?.let { File(it).isFile } == true)
        }
    }

    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(modifier = Modifier.widthIn(max = 1080.dp).fillMaxSize()
            .padding(horizontal = Atlas.gutter).padding(top = 20.dp)) {
            ScreenHeading("NASA / APOD", "Фотоархив", "Публикаций на устройстве · ${archive.size}")
            Spacer(Modifier.height(12.dp))
            Row(
                Modifier.fillMaxWidth().clip(Atlas.frame)
                    .background(Brush.horizontalGradient(listOf(Color(0xFF493524), Atlas.panel)))
                    .clickable { historyMode = true }.padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(Modifier.size(42.dp).background(Atlas.amber, RoundedCornerShape(10.dp)),
                    contentAlignment = Alignment.Center) {
                    Text(tr("✦"), color = Atlas.night, style = MaterialTheme.typography.headlineSmall)
                }
                Column(Modifier.weight(1f)) {
                    Text(tr("Этот день в истории"), color = Atlas.paper, style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold)
                    Text(tr("Снимки NASA за эту дату в разные годы"), color = Atlas.mist,
                        style = MaterialTheme.typography.bodySmall)
                }
                Text(tr("→"), color = Atlas.amber, style = MaterialTheme.typography.headlineSmall)
            }
            Spacer(Modifier.height(18.dp))
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                modifier = Modifier.fillMaxWidth(),
                label = { Text(tr("Поиск по дате или названию")) },
                singleLine = true
            )
            TextButton(onClick = { timelineMode = true }) { Text(tr("Лента времени")) }
            ArchiveFilters(year, month, media, offline, { year = it }, { month = it }, { media = it }, { offline = it })
            Spacer(Modifier.height(14.dp))
            when {
                archive.isEmpty() && refreshState is RefreshState.Loading -> Box(
                    Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center
                ) { LoadingArtwork() }
                archive.isEmpty() -> Box(
                    Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center
                ) {
                    MessageCard(
                        "Архив пуст",
                        "Откройте «Сегодня» и загрузите снимок NASA. Он сохранится здесь.",
                        null,
                        null
                    )
                }
                filtered.isEmpty() -> Box(
                    Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center
                ) {
                    MessageCard("Ничего не найдено", "Попробуйте другую дату или название.", null, null)
                }
                else -> LazyVerticalGrid(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    columns = GridCells.Adaptive(150.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(20.dp)
                ) {
                    items(filtered, key = { it.date }) { item ->
                        Column(Modifier.clickable { onOpen(item.date) }) {
                            ApodArtwork(item, Modifier.fillMaxWidth().aspectRatio(1.3f).clip(Atlas.frame))
                            Spacer(Modifier.height(8.dp))
                            Text(formatApodDate(item.date), style = MaterialTheme.typography.labelSmall, color = Atlas.amber)
                            Text(item.title, style = MaterialTheme.typography.titleMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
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
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).wrapContentWidth(Alignment.CenterHorizontally).widthIn(max = 720.dp).fillMaxWidth().padding(Atlas.gutter),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        TextButton(onClick = onBack) { Text(tr("← Назад")) }
        if (entry == null) {
            MessageCard("Запись не найдена", "Этого снимка пока нет в архиве.", null, null)
        } else {
            val item = entry!!
            ScreenHeading("ИСТОРИЯ СНИМКА", item.title, formatApodDate(item.date))
            var showPhoto by remember(item.date) { mutableStateOf(false) }
            androidx.compose.runtime.LaunchedEffect(item.date) { showPhoto = true }
            androidx.compose.animation.AnimatedVisibility(visible = showPhoto,
                enter = androidx.compose.animation.fadeIn() + androidx.compose.animation.expandVertically()) {
                ApodArtwork(item, Modifier.fillMaxWidth().height(300.dp), scale = ContentScale.Fit)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                MediaBadge(item)
                FavoriteButton(item, model)
            }
            PhotoActions(item)
            if (item.mediaType == "video") {
                Button(onClick = { runCatching { uriHandler.openUri(item.url) } }) {
                    Text(tr("Открыть видео NASA"))
                }
            }
            Text(item.explanation, modifier = Modifier.widthIn(max = 640.dp), style = MaterialTheme.typography.bodyLarge, lineHeight = MaterialTheme.typography.bodyLarge.lineHeight)
            item.copyright?.let { Text("© $it", style = MaterialTheme.typography.bodySmall) }
            Spacer(Modifier.height(20.dp))
        }
    }
}

@Composable
fun FavoritesScreen(model: ApodViewModel, onOpen: (String) -> Unit, onBrowse: () -> Unit) {
    val favorites by model.favorites.collectAsState()
    val bookmarks by model.bookmarks.collectAsState()
    var addDialog by remember { mutableStateOf(false) }
    Column(modifier = Modifier.fillMaxSize().padding(horizontal = 20.dp)) {
        Spacer(Modifier.height(20.dp))
        ScreenHeading("ЛИЧНЫЙ АРХИВ", "Избранное", "Сохранено · ${favorites.size + bookmarks.size}")
        Spacer(Modifier.height(16.dp))
        OutlinedButton(onClick = { addDialog = true }) { Text(tr("+ Добавить космический объект")) }
        Spacer(Modifier.height(16.dp))
        if (favorites.isEmpty() && bookmarks.isEmpty()) {
            MessageCard("Пока нет закладок", "Откройте снимок и нажмите «В избранное». Сохранённые снимки появятся здесь.", "Выбрать снимок", onBrowse)
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                if (favorites.isNotEmpty()) {
                    item { Text(tr("Фотографии NASA"), style = MaterialTheme.typography.titleMedium) }
                    items(favorites, key = { "photo:${it.date}" }) { item ->
                        EntryRow(item, onClick = { onOpen(item.date) })
                    }
                }
                if (bookmarks.isNotEmpty()) {
                    item { Text(tr("События и объекты"), style = MaterialTheme.typography.titleMedium) }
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
        Text(tr(title), style = MaterialTheme.typography.headlineLarge, fontFamily = androidx.compose.ui.text.font.FontFamily.Serif)
        Text(tr(subtitle), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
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
                Text(tr(if (entry.mediaType == "video") "Видео" else "Фото"), style = MaterialTheme.typography.bodySmall)
            }
            if (entry.isFavorite) AtlasIcon("saved", "В избранном", Atlas.amber)
        }
    }
}

@Composable
internal fun ApodArtwork(entry: ApodEntry, modifier: Modifier = Modifier, scale: ContentScale = ContentScale.Crop) {
    val imagePath = entry.localImagePath?.let(::File)?.takeIf { it.isFile } 
    val model = imagePath ?: if (entry.mediaType == "video") entry.thumbnailUrl else entry.url
    var imageError by remember(model) { mutableStateOf(false) }
    var loading by remember(model) { mutableStateOf(model != null) }
    Box(
        modifier = modifier.background(
            Atlas.panel,
            Atlas.frame
        ),
        contentAlignment = Alignment.Center
    ) {
        if (model != null) {
            if (loading) PhotoPlaceholder()
            AsyncImage(
                model = model,
                contentDescription = entry.title,
                contentScale = scale,
                modifier = Modifier.fillMaxSize(),
                onSuccess = { imageError = false; loading = false },
                onError = { imageError = true; loading = false }
            )
        }
        if (model == null || imageError) {
            Text(tr(if (entry.mediaType == "video") "▶ Видео NASA" else "Снимок недоступен"), color = Color.White)
        } else if (entry.mediaType == "video") {
            Surface(color = Color.Black.copy(alpha = 0.65f), shape = RoundedCornerShape(14.dp)) {
                Text(tr("▶ Видео"), modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp), color = Color.White)
            }
        }
    }
}

@Composable
private fun FavoriteButton(entry: ApodEntry, model: ApodViewModel) {
    FilledTonalButton(onClick = { model.setFavorite(entry.date, !entry.isFavorite) }, modifier = favoriteMotion(entry.isFavorite)) {
        Text(tr(if (entry.isFavorite) "Сохранено" else "В избранное"))
    }
}

@Composable
private fun MediaBadge(entry: ApodEntry) {
    Surface(color = MaterialTheme.colorScheme.secondaryContainer, shape = RoundedCornerShape(12.dp)) {
        Text(
            tr(if (entry.mediaType == "video") "ВИДЕО" else "ФОТО"),
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
            style = MaterialTheme.typography.labelSmall
        )
    }
}

@Composable
private fun LoadingArtwork() {
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        LinearProgressIndicator(Modifier.fillMaxWidth())
        Text(tr("Загружаем публикации…"), style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
private fun MessageCard(title: String, message: String, buttonText: String?, onClick: (() -> Unit)?) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(tr(title), style = MaterialTheme.typography.titleLarge)
            Text(tr(message), style = MaterialTheme.typography.bodyMedium)
            if (buttonText != null && onClick != null) Button(onClick = onClick) { Text(tr(buttonText)) }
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
            Text(tr(if (bookmark.kind == "event") "СОБЫТИЕ" else "ОБЪЕКТ"), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
            Text(bookmark.title, style = MaterialTheme.typography.titleMedium)
            Text(bookmark.description, maxLines = 4, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodyMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                bookmark.sourceUrl?.let { url ->
                    TextButton(onClick = { runCatching { uriHandler.openUri(url) } }) { Text(tr("Источник")) }
                }
                TextButton(onClick = onRemove) { Text(tr("Убрать")) }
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
        title = { Text(tr("Космический объект")) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(title, { title = it }, label = { Text(tr("Название")) }, singleLine = true)
                OutlinedTextField(description, { description = it }, label = { Text(tr("Описание")) }, minLines = 3)
            }
        },
        confirmButton = {
            TextButton(onClick = { onSave(title.trim(), description.trim()) }, enabled = title.isNotBlank()) {
                Text(tr("Сохранить"))
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(tr("Отмена")) } }
    )
}

@Composable
internal fun formatApodDate(value: String): String {
    val locale = Locale.forLanguageTag(if (LocalAtlasLanguage.current == "kk") "kk-KZ" else "ru-RU")
    return runCatching {
    LocalDate.parse(value).format(DateTimeFormatter.ofPattern("d MMMM yyyy", locale))
}.getOrDefault(value)
}
