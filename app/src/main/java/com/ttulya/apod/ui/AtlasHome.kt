package com.ttulya.apod.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ttulya.apod.ui.theme.Atlas
import com.ttulya.apod.domain.ApodEntry
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private val Paper = Atlas.paper
private val Ink = Atlas.night

@Composable
fun TodayScreen(model: ApodViewModel, onOpen: (String) -> Unit) {
    val archive by model.archive.collectAsState()
    val state by model.refreshState.collectAsState()
    val today = LocalDate.now(ZoneId.of("Asia/Almaty"))
    val todayEntry = archive.firstOrNull { it.date == today.toString() }
    val sameDayEntry = archive
        .filter { entry -> runCatching { LocalDate.parse(entry.date).let { date -> date.month == today.month && date.dayOfMonth == today.dayOfMonth && date.isBefore(today) } }.getOrDefault(false) }
        .maxByOrNull { it.date }
    val articleEntry = todayEntry ?: sameDayEntry ?: archive.maxByOrNull { it.date }
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val wide = maxWidth >= 720.dp
        val gutter = if (wide) 32.dp else Atlas.gutter
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = gutter),
            verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Spacer(Modifier.height(4.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(tr("NASA  /  APOD"), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary, letterSpacing = 2.sp)
                    Text(tr("Атлас неба"), style = MaterialTheme.typography.headlineLarge, fontFamily = FontFamily.Serif)
                }
                TextButton(onClick = model::refresh, enabled = state !is RefreshState.Loading) {
                    Text(tr(if (state is RefreshState.Loading) "Обновляем…" else "Обновить"))
                }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            if (articleEntry != null) {
                val article = articleEntry

                if (wide) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(18.dp)) {
                        Cover(article, Modifier.weight(1.65f).height(340.dp)) { onOpen(article.date) }
                        ArticleNote(article, model, Modifier.weight(1f).heightIn(min = 340.dp), excerptLines = 7) { onOpen(article.date) }
                    }
                } else {
                    Cover(article, Modifier.fillMaxWidth().height(300.dp)) { onOpen(article.date) }
                    ArticleNote(article, model, Modifier.fillMaxWidth()) { onOpen(article.date) }
                }
            } else if (state is RefreshState.Loading) {
                LinearProgressIndicator(Modifier.fillMaxWidth())
            } else {
                Column(
                    Modifier.fillMaxWidth().background(Paper, Atlas.frame).padding(22.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(formatApodDate(today.toString()), color = Ink, style = MaterialTheme.typography.labelLarge)
                    Text(tr("Снимок за эту дату пока не загрузился"), color = Ink, style = MaterialTheme.typography.titleLarge, fontFamily = FontFamily.Serif)
                    Text(tr("Проверьте интернет и попробуйте снова. В архиве есть другие фотографии NASA."), color = Ink, style = MaterialTheme.typography.bodyMedium)
                    Button(onClick = model::refresh) { Text(tr("Загрузить снимок")) }
                }
            }
            if (state is RefreshState.Error) {
                Text(tr((state as RefreshState.Error).message), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            val related = archive.filterNot { it.date == articleEntry?.date }.take(if (wide) 3 else 2)
            if (related.isNotEmpty()) {
                Text(tr("Из фотоархива"), style = MaterialTheme.typography.headlineSmall, fontFamily = FontFamily.Serif)
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    related.forEach { item ->
                        Column(Modifier.weight(1f).clickable { onOpen(item.date) }) {
                            ApodArtwork(item, Modifier.fillMaxWidth().height(if (wide) 120.dp else 94.dp).clip(RoundedCornerShape(8.dp)))
                            Spacer(Modifier.height(7.dp))
                            Text(item.title, style = MaterialTheme.typography.titleMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            Text(formatApodDate(item.date), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
            Spacer(Modifier.height(14.dp))
        }
    }
}

@Composable
private fun Cover(entry: ApodEntry, modifier: Modifier, open: () -> Unit) {
    val today = LocalDate.now(ZoneId.of("Asia/Almaty")).toString()
    Box(modifier.clip(Atlas.frame).clickable(onClick = open)) {
        ApodArtwork(entry, Modifier.fillMaxSize())
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(0f to Color.Transparent, 0.24f to Color.Transparent, 1f to Color.Black.copy(alpha = .94f))))
        Column(Modifier.align(Alignment.BottomStart).padding(20.dp)) {
            Text(tr(if (entry.date == today) "ПУБЛИКАЦИЯ ДНЯ" else "ИЗ АРХИВА NASA"), color = Color.White, style = MaterialTheme.typography.labelMedium, letterSpacing = 2.sp)
            Text(entry.title, color = Color.White, style = MaterialTheme.typography.headlineLarge, maxLines = 3, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun ArticleNote(entry: ApodEntry, model: ApodViewModel, modifier: Modifier, excerptLines: Int = 4, open: () -> Unit) {
    Column(modifier.background(Paper, Atlas.frame).padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(formatApodDate(entry.date), color = Ink, style = MaterialTheme.typography.labelSmall)
        Text(entry.explanation, color = Ink, style = MaterialTheme.typography.bodyLarge, maxLines = excerptLines, overflow = TextOverflow.Ellipsis)
        HorizontalDivider(color = Ink.copy(alpha = .22f))
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
            TextButton(onClick = open) { Text(tr("Открыть публикацию"), color = Ink, fontWeight = FontWeight.Bold) }
            IconToggleButton(checked = entry.isFavorite, onCheckedChange = { model.setFavorite(entry.date, it) }) {
                AtlasIcon(if (entry.isFavorite) "saved" else "favorites", if (entry.isFavorite) "Убрать из избранного" else "В избранное", Ink)
            }
        }
    }
}
