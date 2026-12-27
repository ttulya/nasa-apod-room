package com.ttulya.apod.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.ttulya.apod.ui.theme.Atlas
import java.time.LocalDate
import java.time.MonthDay
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale

// APOD began on 16 June 1995. Leap days are included only in leap years.
internal fun historyDates(day: MonthDay, today: LocalDate): List<LocalDate> =
    (today.year downTo 1995).mapNotNull { year ->
        val date = if (day.isValidYear(year)) day.atYear(year) else return@mapNotNull null
        date.takeIf { it >= LocalDate.of(1995, 6, 16) && it <= today }
    }

@Composable
fun DayInHistoryScreen(model: ApodViewModel, onOpen: (String) -> Unit, onBack: () -> Unit) {
    val today = LocalDate.now(ZoneOffset.UTC)
    val formatter = remember { DateTimeFormatter.ofPattern("dd.MM", Locale.ROOT) }
    var input by rememberSaveable { mutableStateOf(today.format(formatter)) }
    var selected by rememberSaveable { mutableStateOf(MonthDay.from(today).toString()) }
    var invalid by rememberSaveable { mutableStateOf(false) }
    var count by rememberSaveable { mutableIntStateOf(5) }
    val dates = remember(selected, today) { historyDates(MonthDay.parse(selected), today) }
    val archive by model.archive.collectAsState()
    val states by model.datePhotoStates.collectAsState()
    val visible = dates.take(count)
    LaunchedEffect(visible) {
        visible.filterNot { date -> archive.any { it.date == date.toString() } }
            .forEach { model.loadDate(it.toString()) }
    }
    Column(Modifier.fillMaxSize().padding(horizontal = Atlas.gutter), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        TextButton(onClick = onBack) { Text(tr("← Фотоархив")) }
        Text(tr("Этот день в истории"), style = MaterialTheme.typography.headlineLarge)
        Text(tr("Публикации NASA APOD за этот день и месяц в разные годы."), color = Atlas.mist)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(input, { input = it; invalid = false }, Modifier.weight(1f),
                label = { Text(tr("День и месяц · ДД.ММ")) }, singleLine = true, isError = invalid)
            Button(onClick = {
                val parsed = runCatching { LocalDate.parse(input.trim() + ".2000", DateTimeFormatter.ofPattern("dd.MM.uuuu").withResolverStyle(java.time.format.ResolverStyle.STRICT)) }.getOrNull()
                if (parsed == null) invalid = true else {
                    selected = MonthDay.from(parsed).toString()
                    count = 5
                    invalid = false
                }
            }) { Text(tr("Найти")) }
        }
        if (invalid) Text(tr("Введите дату в формате ДД.ММ, например 27.12."), color = MaterialTheme.colorScheme.error)
        LazyColumn(verticalArrangement = Arrangement.spacedBy(16.dp), contentPadding = PaddingValues(bottom = 24.dp)) {
            items(visible, key = { it.toString() }) { date ->
                val key = date.toString()
                val entry = archive.firstOrNull { it.date == key }
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(formatApodDate(key), color = Atlas.amber, style = MaterialTheme.typography.labelLarge)
                    if (entry != null) {
                        ApodArtwork(entry, Modifier.fillMaxWidth().height(200.dp).clip(Atlas.frame).clickable { onOpen(key) })
                        Text(entry.title, style = MaterialTheme.typography.titleLarge)
                        TextButton(onClick = { onOpen(key) }) { Text(tr("Открыть публикацию")) }
                    } else if (states[key] == DatePhotoLoadState.UNAVAILABLE) {
                        Text(tr("NASA не вернула публикацию за эту дату."), color = Atlas.mist)
                        TextButton(onClick = { model.loadDate(key) }) { Text(tr("Повторить запрос")) }
                    } else {
                        LinearProgressIndicator(Modifier.fillMaxWidth())
                        Text(tr("Запрашиваем NASA…"), color = Atlas.mist)
                    }
                }
            }
            if (count < dates.size) item {
                OutlinedButton(onClick = { count += 5 }, modifier = Modifier.fillMaxWidth()) { Text(tr("Показать более ранние годы")) }
            }
            if (dates.isEmpty()) item { Text(tr("За выбранный день публикаций APOD ещё нет."), color = Atlas.mist) }
        }
    }
}
