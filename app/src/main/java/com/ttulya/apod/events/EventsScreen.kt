package com.ttulya.apod.events

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Card
import androidx.compose.material3.FilterChip
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.ttulya.apod.domain.ApodRepositoryFactory
import com.ttulya.apod.domain.SpaceBookmark
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale
import kotlinx.coroutines.launch

private val ru = Locale.forLanguageTag("ru")
private val dateFormat = DateTimeFormatter.ofPattern("d MMMM, HH:mm", ru)
private val dayFormat = DateTimeFormatter.ofPattern("d MMMM yyyy", ru)
private val eventFilters = listOf(
    null to "Все",
    AstronomyEventType.MOON_PHASE to "Луна",
    AstronomyEventType.METEOR_SHOWER to "Потоки",
    AstronomyEventType.ECLIPSE to "Затмения",
    AstronomyEventType.PLANET_ALIGNMENT to "Парады"
)

@Composable
fun EventsScreen() {
    val context = LocalContext.current
    val uriHandler = LocalUriHandler.current
    val repository = remember(context) { ApodRepositoryFactory.create(context) }
    val scope = rememberCoroutineScope()
    val bookmarks by repository.observeBookmarks().collectAsState(initial = emptyList())
    val bookmarkIds = bookmarks.mapTo(mutableSetOf()) { it.id }

    var month by remember { mutableStateOf(YearMonth.from(LocalDate.now(EventCatalog.astanaZone))) }
    var selectedDay by remember { mutableStateOf<LocalDate?>(null) }
    var selectedType by remember { mutableStateOf<AstronomyEventType?>(null) }
    var result by remember { mutableStateOf(EventCatalogResult(emptyList(), false)) }
    var loading by remember { mutableStateOf(true) }
    var bookmarkError by remember { mutableStateOf(false) }

    LaunchedEffect(month.year) {
        loading = true
        result = EventCatalog.forYear(context, month.year)
        loading = false
    }

    val monthEvents = result.events.filter { YearMonth.from(it.time) == month }
    val visibleEvents = monthEvents.filter { event ->
        (selectedDay == null || event.time.toLocalDate() == selectedDay) &&
            (selectedType == null || event.type == selectedType)
    }

    LazyColumn(modifier = Modifier.padding(horizontal = 18.dp)) {
        item {
            Text("Календарь неба", style = MaterialTheme.typography.headlineMedium,
                modifier = Modifier.padding(top = 20.dp, bottom = 4.dp))
            Text("Время событий указано для Астаны", style = MaterialTheme.typography.bodyMedium)
            if (loading) LinearProgressIndicator(modifier = Modifier.fillMaxWidth().padding(top = 12.dp))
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
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.horizontalScroll(rememberScrollState())
            ) {
                eventFilters.forEach { (type, label) ->
                    FilterChip(
                        selected = selectedType == type,
                        onClick = { selectedType = type },
                        label = { Text(label) }
                    )
                }
            }
            if (result.moonPhasesUnavailable) {
                Text("Фазы Луны временно недоступны. Проверьте соединение; сохранённые данные и другие события остаются в календаре.",
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(top = 8.dp))
            }
            if (bookmarkError) {
                Text("Не удалось сохранить закладку.", style = MaterialTheme.typography.bodySmall)
            }
            Spacer(Modifier.size(8.dp))
        }
        if (!loading && visibleEvents.isEmpty()) item {
            Text(
                when {
                    selectedType == AstronomyEventType.PLANET_ALIGNMENT ->
                        "Даты парадов планет для Астаны пока не подтверждены."
                    selectedDay != null -> "На выбранную дату событий этой категории нет."
                    else -> "В этом месяце событий этой категории нет."
                },
                modifier = Modifier.padding(vertical = 12.dp)
            )
        }
        items(visibleEvents, key = { it.id }) { event ->
            Card(modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(event.title, style = MaterialTheme.typography.titleMedium,
                            modifier = Modifier.weight(1f))
                        TextButton(onClick = {
                            bookmarkError = false
                            scope.launch {
                                runCatching {
                                    if (event.id in bookmarkIds) repository.removeBookmark(event.id)
                                    else repository.saveBookmark(SpaceBookmark(
                                        id = event.id,
                                        kind = "event",
                                        title = event.title,
                                        description = buildString {
                                            append(event.time.format(dayFormat))
                                            event.timingNote?.let { append(" · ").append(it) }
                                            event.visibilityNote?.let { append(" · ").append(it) }
                                        },
                                        sourceUrl = event.sourceUrl
                                    ))
                                }.onFailure { bookmarkError = true }
                            }
                        }) { Text(if (event.id in bookmarkIds) "★" else "☆") }
                    }
                    Text(
                        if (event.hasExactTime) event.time.format(dateFormat)
                        else event.timingNote ?: event.time.format(dayFormat),
                        style = MaterialTheme.typography.bodyMedium
                    )
                    if (event.hasExactTime) event.timingNote?.let {
                        Text(it, style = MaterialTheme.typography.bodySmall)
                    }
                    event.visibilityNote?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
                    TextButton(onClick = { uriHandler.openUri(event.sourceUrl) }) {
                        Text("Источник: ${sourceName(event)} ↗")
                    }
                }
            }
        }
        item {
            Spacer(Modifier.size(12.dp))
            Text("Парады планет", style = MaterialTheme.typography.titleMedium)
            Text("Даты появятся после проверки состава планет и условий видимости для Астаны.",
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(top = 8.dp))
            TextButton(onClick = { uriHandler.openUri("https://science.nasa.gov/solar-system/skywatching/planetary-alignments-and-planet-parades/") }) {
                Text("Как NASA объясняет парады планет ↗")
            }
            Text("Прогнозы метеорных потоков IMO включены для 2027 года; ежегодно проверяйте обновления.",
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(bottom = 24.dp))
        }
    }
}

private fun sourceName(event: AstronomyEvent): String = when (event.type) {
    AstronomyEventType.MOON_PHASE -> "U.S. Naval Observatory"
    AstronomyEventType.METEOR_SHOWER -> "International Meteor Organization (IMO) – www.imo.net · 2027"
    AstronomyEventType.ECLIPSE -> "NASA"
    AstronomyEventType.PLANET_ALIGNMENT -> "NASA"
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
