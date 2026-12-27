package com.ttulya.apod.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.ttulya.apod.ui.theme.Atlas
import java.io.File
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneOffset
import java.time.format.TextStyle
import java.util.Locale

@Composable
fun ArchiveFilters(year: Int, month: Int, media: String, offline: Boolean,
                   onYear: (Int) -> Unit, onMonth: (Int) -> Unit, onMedia: (String) -> Unit, onOffline: (Boolean) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    TextButton(onClick = { expanded = !expanded }) { Text(tr("Фильтры") + if (expanded) " ▴" else " ▾") }
    if (!expanded) return
    val years = (LocalDate.now().year downTo 1995).toList()
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        ChoiceMenu(tr("Год"), if (year == 0) tr("Все") else year.toString(), listOf(0) + years,
            { if (it == 0) tr("Все") else it.toString() }, onYear)
        ChoiceMenu(tr("Месяц"), if (month == 0) tr("Все") else monthName(month), (0..12).toList(),
            { if (it == 0) tr("Все") else monthName(it) }, onMonth)
    }
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        listOf("all" to "Все", "image" to "Только фотографии", "video" to "Только видео").forEach { (id, label) ->
            FilterChip(selected = media == id, onClick = { onMedia(id) }, label = { Text(tr(label)) })
        }
    }
    Row { Checkbox(checked = offline, onCheckedChange = onOffline); Text(tr("Доступно без интернета"), Modifier.padding(top = 12.dp)) }
}

@Composable
private fun monthName(month: Int): String = java.time.Month.of(month)
    .getDisplayName(TextStyle.FULL_STANDALONE, Locale.forLanguageTag(if (LocalAtlasLanguage.current == "kk") "kk-KZ" else "ru-RU"))

@Composable
private fun <T> ChoiceMenu(label: String, value: String, options: List<T>, display: @Composable (T) -> String, change: (T) -> Unit) {
    var open by remember { mutableStateOf(false) }
    Box {
        OutlinedButton(onClick = { open = true }) { Text("$label · $value ▾") }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            options.forEach { option -> DropdownMenuItem(text = { Text(display(option)) }, onClick = { change(option); open = false }) }
        }
    }
}

@Composable
fun TimelineScreen(model: ApodViewModel, onOpen: (String) -> Unit, onBack: () -> Unit) {
    val today = LocalDate.now(ZoneOffset.UTC)
    var year by rememberSaveable { mutableIntStateOf(today.year) }
    var month by rememberSaveable { mutableIntStateOf(today.monthValue) }
    var count by rememberSaveable { mutableIntStateOf(7) }
    val archive by model.archive.collectAsState()
    val states by model.datePhotoStates.collectAsState()
    val dates = remember(year, month, today) {
        val ym = YearMonth.of(year, month)
        (ym.lengthOfMonth() downTo 1).map { ym.atDay(it) }.filter { it >= LocalDate.of(1995, 6, 16) && it <= today }
    }
    LaunchedEffect(year, month, count) {
        dates.take(count).filterNot { date -> archive.any { it.date == date.toString() } }.forEach { model.loadDate(it.toString()) }
    }
    Column(Modifier.fillMaxSize().padding(horizontal = Atlas.gutter), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        TextButton(onClick = onBack) { Text("← " + tr("Архив")) }
        Text(tr("Лента времени"), style = MaterialTheme.typography.headlineLarge)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items((today.year downTo 1995).toList()) { item ->
                FilterChip(selected = year == item, onClick = { year = item; count = 7 }, label = { Text(item.toString()) })
            }
        }
        ChoiceMenu(tr("Месяц"), monthName(month), (1..12).toList(), { monthName(it) }) { month = it; count = 7 }
        LazyColumn(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            items(dates.take(count), key = { it.toString() }) { date ->
                val key = date.toString()
                val entry = archive.firstOrNull { it.date == key }
                Column {
                    Text(formatApodDate(key), color = Atlas.amber)
                    if (entry != null) {
                        ApodArtwork(entry, Modifier.fillMaxWidth().height(180.dp).clip(Atlas.frame).clickable { onOpen(key) })
                        TextButton(onClick = { onOpen(key) }) { Text(entry.title) }
                    } else if (states[key] == DatePhotoLoadState.UNAVAILABLE) {
                        TextButton(onClick = { model.loadDate(key) }) { Text(tr("Повторить загрузку")) }
                    } else LinearProgressIndicator(Modifier.fillMaxWidth())
                }
            }
            if (count < dates.size) item { OutlinedButton(onClick = { count += 7 }) { Text(tr("Показать")) } }
        }
    }
}
