package com.ttulya.apod.events

import androidx.compose.foundation.background
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.FilterChip
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.layout.ContentScale
import coil3.compose.AsyncImage
import com.ttulya.apod.ui.ApodViewModel
import com.ttulya.apod.domain.ApodEntry
import com.ttulya.apod.domain.SpaceBookmark
import java.time.LocalDate
import java.time.Instant
import java.time.ZoneOffset
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale
import kotlinx.coroutines.launch

private val InkPanel = Color(0xff122026)
private val Paper = Color(0xfff4f2e6)
private val Tide = Color(0xff94e1db)
private val Mist = Color(0xffc1ccce)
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
fun EventsScreen(model: ApodViewModel, onOpenPhoto: (String) -> Unit) {
    val context = LocalContext.current
    val uriHandler = LocalUriHandler.current
    val repository = remember(context) { com.ttulya.apod.domain.ApodRepositoryFactory.create(context) }
    val scope = rememberCoroutineScope()
    val apodArchive by model.archive.collectAsState()
    val bookmarks by repository.observeBookmarks().collectAsState(initial = emptyList())
    val bookmarkIds = bookmarks.mapTo(mutableSetOf()) { it.id }

    var month by remember { mutableStateOf(YearMonth.from(LocalDate.now(EventCatalog.astanaZone))) }
    var selectedDay by remember { mutableStateOf<LocalDate?>(null) }
    var selectedType by remember { mutableStateOf<AstronomyEventType?>(null) }
    var result by remember { mutableStateOf(EventCatalogResult(emptyList(), false)) }
    var loading by remember { mutableStateOf(true) }
    var bookmarkError by remember { mutableStateOf(false) }
    var showDatePicker by remember { mutableStateOf(false) }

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

    val today = LocalDate.now(EventCatalog.astanaZone)
    val chooseMonth: (YearMonth) -> Unit = {
        month = it
        selectedDay = null
    }
    val picker: @Composable () -> Unit = {
        Column(Modifier.fillMaxWidth().background(InkPanel, RoundedCornerShape(24.dp)).padding(18.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(month.month.getDisplayName(TextStyle.FULL_STANDALONE, ru)
                    .replaceFirstChar { it.titlecase(ru) }, fontFamily = FontFamily.Serif,
                    fontSize = 30.sp, color = Paper, modifier = Modifier.weight(1f))
                Text(month.year.toString(), color = Mist, fontFamily = FontFamily.Monospace)
                TextButton(onClick = { showDatePicker = true }) { Text("Выбрать дату") }
                TextButton(enabled = month > YearMonth.of(1701, 1),
                    onClick = { chooseMonth(month.minusMonths(1)) }) { Text("‹", fontSize = 24.sp) }
                TextButton(enabled = month < YearMonth.of(2100, 12),
                    onClick = { chooseMonth(month.plusMonths(1)) }) { Text("›", fontSize = 24.sp) }
            }
            Spacer(Modifier.height(12.dp))
            CalendarGrid(month, monthEvents.map { it.time.toLocalDate() }.toSet(), selectedDay) {
                selectedDay = if (selectedDay == it) null else it
            }
        }
    }
    val agenda: @Composable () -> Unit = {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(selectedDay?.format(dayFormat) ?: "События месяца",
                fontFamily = FontFamily.Serif, color = Paper, fontSize = 28.sp)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.horizontalScroll(rememberScrollState())) {
                eventFilters.forEach { (type, label) ->
                    FilterChip(selected = selectedType == type, onClick = { selectedType = type },
                        label = { Text(label) })
                }
            }
            if (loading) LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            if (result.moonPhasesUnavailable) Text("Не удалось загрузить фазы Луны.",
                style = MaterialTheme.typography.bodySmall)
            if (bookmarkError) Text("Не удалось сохранить закладку.")
            if (!loading && visibleEvents.isEmpty()) Text(
                "В расписании нет событий на выбранный период.", color = Mist)
            visibleEvents.forEach { event ->
                val photoDate = event.time.toLocalDate().toString()
                val eventPhoto by remember(model, photoDate) { model.observeByDate(photoDate) }
                    .collectAsState(initial = null)
                LaunchedEffect(photoDate, eventPhoto) {
                    if (eventPhoto == null) model.loadDate(photoDate)
                }
                val displayedPhoto = eventPhoto ?: apodArchive.firstOrNull()
                Column(Modifier.fillMaxWidth().background(InkPanel, RoundedCornerShape(16.dp)).padding(18.dp)) {
                    EventPhoto(displayedPhoto, eventPhoto == null, onOpenPhoto)
                    Text(if (event.hasExactTime) event.time.format(dateFormat) else event.time.format(dayFormat),
                        fontFamily = FontFamily.Monospace, style = MaterialTheme.typography.labelMedium, color = Tide)
                    Text(event.title, style = MaterialTheme.typography.titleLarge, color = Paper,
                        modifier = Modifier.padding(vertical = 6.dp))
                    event.timingNote?.let { Text(it, style = MaterialTheme.typography.bodyMedium, color = Mist) }
                    event.visibilityNote?.let { Text(it, style = MaterialTheme.typography.bodyMedium, color = Mist) }
                    Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        TextButton(onClick = { uriHandler.openUri(event.sourceUrl) }) {
                            Text(sourceName(event) + " ↗")
                        }
                        TextButton(onClick = {
                            bookmarkError = false
                            scope.launch {
                                try {
                                    if (event.id in bookmarkIds) repository.removeBookmark(event.id)
                                    else repository.saveBookmark(SpaceBookmark(id = event.id, kind = "event",
                                        title = event.title, description = event.time.format(dayFormat),
                                        sourceUrl = event.sourceUrl))
                                } catch (exception: java.io.IOException) {
                                    bookmarkError = true
                                } catch (exception: android.database.SQLException) {
                                    bookmarkError = true
                                }
                            }
                        }) { Text(if (event.id in bookmarkIds) "В закладках ✓" else "Сохранить") }
                    }
                }
            }
        }
    }
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val wide = maxWidth >= 760.dp
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())
            .padding(horizontal = if (wide) 32.dp else 16.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)) {
            Text("АСТАНА   /   КАЛЕНДАРЬ", style = MaterialTheme.typography.labelMedium,
                fontFamily = FontFamily.Monospace, color = Tide, letterSpacing = 2.sp)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Ночное небо", fontSize = if (wide) 44.sp else 32.sp, color = Paper,
                    fontFamily = FontFamily.Serif, modifier = Modifier.weight(1f))
                if (month != YearMonth.from(today)) TextButton(onClick = { chooseMonth(YearMonth.from(today)) }) {
                    Text("Сегодня")
                }
            }
            if (wide) Row(horizontalArrangement = Arrangement.spacedBy(24.dp)) {
                Box(Modifier.weight(1f)) { picker() }
                Box(Modifier.weight(1.15f)) { agenda() }
            } else {
                picker()
                agenda()
            }
            ReminderPermission()
        }
    }
    if (showDatePicker) {
        val pickerState = rememberDatePickerState(
            initialSelectedDateMillis = (selectedDay ?: today).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    pickerState.selectedDateMillis?.let { millis ->
                        val date = Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate()
                        month = YearMonth.from(date)
                        selectedDay = date
                    }
                    showDatePicker = false
                }) { Text("Показать") }
            },
            dismissButton = { TextButton(onClick = { showDatePicker = false }) { Text("Отмена") } }
        ) { DatePicker(state = pickerState) }
    }
}

@Composable
private fun EventPhoto(entry: ApodEntry?, usingArchiveFallback: Boolean, onOpenPhoto: (String) -> Unit) {
    if (entry == null) {
        Text("Загружаем фотографию NASA…", color = Mist, modifier = Modifier.padding(vertical = 14.dp))
        return
    }
    val local = entry.localImagePath?.let { path -> java.io.File(path) }?.takeIf { it.isFile }
    val model: Any = local ?: if (entry.mediaType == "video") entry.thumbnailUrl ?: entry.url else entry.url
    AsyncImage(model = model, contentDescription = entry.title, contentScale = ContentScale.Crop,
        modifier = Modifier.fillMaxWidth().height(190.dp).background(Color(0xff25373b), RoundedCornerShape(12.dp))
            .clickable { onOpenPhoto(entry.date) })
    Text(if (usingArchiveFallback) "Из фотоархива NASA · ${entry.title}" else entry.title,
        color = Mist, style = MaterialTheme.typography.labelMedium,
        modifier = Modifier.padding(top = 6.dp, bottom = 6.dp))
}

@Composable
private fun ReminderPermission() {
    if (android.os.Build.VERSION.SDK_INT < 33) return
    val context = LocalContext.current
    var allowed by remember { mutableStateOf(context.checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS)
        == android.content.pm.PackageManager.PERMISSION_GRANTED) }
    val launcher = androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.RequestPermission()) { allowed = it }
    if (!allowed) TextButton(onClick = { launcher.launch(android.Manifest.permission.POST_NOTIFICATIONS) }) {
        Text("Включить напоминания о событиях")
    }
}

private fun sourceName(event: AstronomyEvent): String = when (event.type) {
    AstronomyEventType.MOON_PHASE -> "USNO"
    AstronomyEventType.METEOR_SHOWER -> "IMO"
    AstronomyEventType.ECLIPSE -> "NASA"
    AstronomyEventType.PLANET_ALIGNMENT -> "Star Walk"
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
                    modifier = Modifier.weight(1f).background(
                        if (date != null && date == selectedDay) Tide
                        else Color.Transparent, RoundedCornerShape(12.dp)
                    ).clickable(enabled = date != null) {
                        if (date != null) onDayClick(date)
                    }.padding(vertical = 11.dp),
                    textAlign = TextAlign.Center,
                    color = if (date != null && date == selectedDay) InkPanel
                        else if (date in eventDates) Tide else Paper
                )
            }
        }
    }
}
