package com.ttulya.apod.events

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private val ru = Locale.forLanguageTag("ru")
private val dateFormat = DateTimeFormatter.ofPattern("d MMMM, HH:mm", ru)

@Composable
fun EventsScreen() {
    val context = LocalContext.current
    var month by remember { mutableStateOf(YearMonth.from(LocalDate.now(ZoneId.of("Asia/Almaty")))) }
    var selectedDay by remember { mutableStateOf<LocalDate?>(null) }
    var events by remember { mutableStateOf<List<AstronomyEvent>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf(false) }

    LaunchedEffect(month.year) {
        loading = true
        error = false
        try {
            events = withContext(Dispatchers.IO) {
                MoonPhaseSource.load(context, month.year) +
                    runCatching { MoonPhaseSource.load(context, month.year - 1) }.getOrDefault(emptyList())
            }.sortedBy { it.time }
        } catch (_: Exception) {
            events = emptyList()
            error = true
        }
        loading = false
    }

    val monthEvents = events.filter { YearMonth.from(it.time) == month }
    val visibleEvents = if (selectedDay == null) monthEvents else monthEvents.filter { it.time.toLocalDate() == selectedDay }

    LazyColumn(modifier = Modifier.padding(horizontal = 18.dp)) {
        item {
            Text("Календарь неба", style = MaterialTheme.typography.headlineMedium,
                modifier = Modifier.padding(top = 20.dp, bottom = 4.dp))
            Text("Время событий указано для Астаны", style = MaterialTheme.typography.bodyMedium)
            Spacer(Modifier.size(16.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = {
                    if (month.year > 1701) { month = month.minusMonths(1); selectedDay = null }
                }) { Text("‹") }
                Text("${month.month.getDisplayName(TextStyle.FULL_STANDALONE, ru)} ${month.year}",
                    style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f),
                    textAlign = TextAlign.Center)
                TextButton(onClick = {
                    if (month.year < 2100) { month = month.plusMonths(1); selectedDay = null }
                }) { Text("›") }
            }
            CalendarGrid(month, monthEvents.map { it.time.toLocalDate() }.toSet(), selectedDay) {
                selectedDay = if (selectedDay == it) null else it
            }
            Spacer(Modifier.size(16.dp))
            Text("Лунные фазы", style = MaterialTheme.typography.titleMedium)
            Text("Источник: U.S. Naval Observatory", style = MaterialTheme.typography.bodySmall)
            Spacer(Modifier.size(8.dp))
        }
        if (loading) item { CircularProgressIndicator() }
        if (error) item { Text("Не удалось загрузить фазы Луны. Проверьте интернет.") }
        if (!loading && !error && visibleEvents.isEmpty()) item {
            Text(if (selectedDay == null) "В этом месяце событий нет." else "На выбранную дату лунной фазы нет.")
        }
        items(visibleEvents) { event ->
            Card(modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(event.title, style = MaterialTheme.typography.titleMedium)
                    Text(event.time.format(dateFormat), style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
        item {
            Spacer(Modifier.size(12.dp))
            Text("Метеорные потоки, затмения и парады планет", style = MaterialTheme.typography.titleMedium)
            Text("Расписание этих событий будет добавлено после подключения проверенных источников.",
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(top = 8.dp, bottom = 24.dp))
        }
    }
}

@Composable
private fun CalendarGrid(
    month: YearMonth,
    eventDates: Set<LocalDate>,
    selectedDay: LocalDate?,
    onDayClick: (LocalDate) -> Unit
) {
    val names = listOf("Пн", "Вт", "Ср", "Чт", "Пт", "Сб", "Вс")
    Row {
        names.forEach { name ->
            Text(name, textAlign = TextAlign.Center,
                style = MaterialTheme.typography.labelMedium, modifier = Modifier.weight(1f))
        }
    }
    val offset = month.atDay(1).dayOfWeek.value - 1
    val weeks = (offset + month.lengthOfMonth() + 6) / 7
    repeat(weeks) { week ->
        Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
            repeat(7) { weekday ->
                val number = week * 7 + weekday - offset + 1
                val date = if (number in 1..month.lengthOfMonth()) month.atDay(number) else null
                val label = when {
                    date == null -> " "
                    date in eventDates -> "$number •"
                    else -> number.toString()
                }
                Text(
                    label,
                    modifier = Modifier.weight(1f).clickable(enabled = date != null) {
                        if (date != null) onDayClick(date)
                    }.padding(vertical = 11.dp),
                    textAlign = TextAlign.Center,
                    color = if (date == selectedDay) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}
