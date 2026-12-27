package com.ttulya.apod.events

import com.ttulya.apod.ui.tr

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
import androidx.compose.foundation.border
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.IconButton
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.TextButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.ttulya.apod.ui.ApodViewModel
import com.ttulya.apod.ui.ApodArtwork
import com.ttulya.apod.ui.theme.Atlas
import com.ttulya.apod.ui.RefreshState
import com.ttulya.apod.domain.SpaceBookmark
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale
import kotlinx.coroutines.launch

private val InkPanel = Atlas.panel
private val Paper = Atlas.paper
private val Tide = Atlas.amber
private val Mist = Atlas.mist
private val ru = Locale.forLanguageTag("ru")
private val dateFormat = DateTimeFormatter.ofPattern("d MMMM yyyy, HH:mm", ru)
private val dayFormat = DateTimeFormatter.ofPattern("d MMMM yyyy", ru)
private val eventFilters = listOf(
    null to "Все",
    AstronomyEventType.MOON_PHASE to "Луна",
    AstronomyEventType.METEOR_SHOWER to "Потоки",
    AstronomyEventType.ECLIPSE to "Затмения",
    AstronomyEventType.PLANET_ALIGNMENT to "Парады"
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EventsScreen(model: ApodViewModel, onOpenPhoto: (String) -> Unit) {
    val context = LocalContext.current
    val uriHandler = LocalUriHandler.current
    val repository = remember(context) { com.ttulya.apod.domain.ApodRepositoryFactory.create(context) }
    val scope = rememberCoroutineScope()
    val apodArchive by model.archive.collectAsState()
    val datePhotoStates by model.datePhotoStates.collectAsState()
    val bookmarks by repository.observeBookmarks().collectAsState(initial = emptyList())
    val bookmarkIds = bookmarks.mapTo(mutableSetOf()) { it.id }

    val today = LocalDate.now(EventCatalog.astanaZone)
    val utcToday = LocalDate.now(ZoneOffset.UTC)
    // Save ISO strings so returning from a photo or rotating the device retains the date.
    var monthKey by rememberSaveable { mutableStateOf(YearMonth.from(today).toString()) }
    var dayKey by rememberSaveable { mutableStateOf<String?>(null) }
    val month = YearMonth.parse(monthKey)
    val selectedDay = dayKey?.let(LocalDate::parse)
    var selectedType by rememberSaveable { mutableStateOf<AstronomyEventType?>(null) }
    var result by remember { mutableStateOf(EventCatalogResult(emptyList(), false)) }
    var loadedYear by remember { mutableStateOf<Int?>(null) }
    var bookmarkError by remember { mutableStateOf(false) }
    var showDatePicker by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(month.year) {
        val requestedYear = month.year
        loadedYear = null
        result = EventCatalog.forYear(context, requestedYear)
        loadedYear = requestedYear
    }

    val loading = loadedYear != month.year
    val monthEvents = if (loading) emptyList()
        else result.events.filter { YearMonth.from(it.time) == month }
    val visibleEvents = monthEvents.filter { event ->
        (selectedDay == null || event.time.toLocalDate() == selectedDay) &&
            (selectedType == null || event.type == selectedType)
    }

    val chooseMonth: (YearMonth) -> Unit = {
        monthKey = it.toString()
        dayKey = null
    }
    val selectDate: (LocalDate) -> Unit = {
        monthKey = YearMonth.from(it).toString()
        dayKey = it.toString()
    }
    val picker: @Composable () -> Unit = {
        Column(
            Modifier.fillMaxWidth().background(InkPanel, RoundedCornerShape(24.dp)).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    enabled = month > YearMonth.of(CalendarYears.first, 1),
                    onClick = { chooseMonth(month.minusMonths(1)) },
                    modifier = Modifier.semantics { contentDescription = "Предыдущий месяц" }
                ) { Text(tr("‹"), fontSize = 28.sp) }
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        month.month.getDisplayName(TextStyle.FULL_STANDALONE, ru)
                            .replaceFirstChar { it.titlecase(ru) },
                        fontFamily = FontFamily.Serif, fontSize = 28.sp, color = Paper,
                        textAlign = TextAlign.Center
                    )
                    Text(month.year.toString(), color = Mist, style = MaterialTheme.typography.titleMedium)
                }
                IconButton(
                    enabled = month < YearMonth.of(CalendarYears.last, 12),
                    onClick = { chooseMonth(month.plusMonths(1)) },
                    modifier = Modifier.semantics { contentDescription = "Следующий месяц" }
                ) { Text(tr("›"), fontSize = 28.sp) }
            }
            FilledTonalButton(onClick = { showDatePicker = true }, modifier = Modifier.fillMaxWidth()) {
                Text(tr("Выбрать дату"))
            }
            CalendarGrid(month, monthEvents.map { it.time.toLocalDate() }.toSet(), selectedDay, today) {
                dayKey = if (selectedDay == it) null else it.toString()
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(Modifier.size(7.dp).background(Tide, CircleShape))
                Text(tr("Есть событие"), color = Mist, style = MaterialTheme.typography.bodySmall)
                Box(Modifier.size(7.dp).border(1.dp, Tide, CircleShape))
                Text(tr("Сегодня"), color = Mist, style = MaterialTheme.typography.bodySmall)
            }
            Text(
                selectedDay?.let { "Выбрано: ${it.format(dayFormat)}" } ?: "Показаны события всего месяца",
                color = Paper, style = MaterialTheme.typography.bodyMedium
            )
            if (selectedDay != null) TextButton(onClick = { dayKey = null }) { Text(tr("Весь месяц")) }
        }
    }
    val agenda: @Composable () -> Unit = {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(selectedDay?.format(dayFormat) ?: tr("События месяца"),
                fontFamily = FontFamily.Serif, color = Paper, fontSize = 28.sp)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.horizontalScroll(rememberScrollState())) {
                eventFilters.forEach { (type, label) ->
                    FilterChip(selected = selectedType == type, onClick = { selectedType = type },
                        label = { Text(tr(label)) })
                }
            }
            if (loading) LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            if (!loading && result.moonPhasesUnavailable) Text(tr("Не удалось загрузить фазы Луны."),
                style = MaterialTheme.typography.bodySmall)
            if (bookmarkError) Text(tr("Не удалось сохранить закладку."))
            if (!loading && visibleEvents.isEmpty()) Text(tr(
                when {
                    selectedDay != null -> "На выбранный день нет событий с текущим фильтром."
                    selectedType != null -> "В этом месяце нет событий выбранного типа."
                    else -> "В расписании на этот месяц пока нет событий."
                }), color = Mist)
            if (!loading && visibleEvents.isEmpty()) selectedDay?.let { date ->
                val dateText = date.toString()
                val exact by remember(model, dateText) { model.observeByDate(dateText) }.collectAsState(initial = null)
                val state by remember(model, dateText) { model.observeDateRefreshState(dateText) }
                    .collectAsState(initial = RefreshState.Loading)
                val allowed = canRequestPhoto(date, utcToday)
                LaunchedEffect(dateText, exact, allowed) { if (exact == null && allowed) model.loadDate(dateText) }
                val presentation = calendarPhotoPresentation(date, exact, apodArchive, datePhotoStates[dateText], utcToday)
                Column(Modifier.fillMaxWidth().background(InkPanel, RoundedCornerShape(18.dp)).padding(16.dp)) {
                    Text("NASA APOD · ${date.format(dayFormat)}", color = Tide)
                    EventPhoto(presentation, date, onOpenPhoto)
                    if (exact == null && state is RefreshState.Error && allowed) {
                        Text((state as RefreshState.Error).message, color = Mist)
                        TextButton(onClick = { model.loadDate(dateText) }) { Text(tr("Повторить загрузку")) }
                    }
                }
            }
            visibleEvents.forEach { event ->
                key(event.id) {
                    val eventDate = event.time.toLocalDate()
                    val photoDate = eventDate.toString()
                    val eventPhoto by remember(model, photoDate) { model.observeByDate(photoDate) }
                        .collectAsState(initial = null)
                    val exactPhoto = eventPhoto ?: apodArchive.firstOrNull { it.date == photoDate }
                    val requestAllowed = canRequestPhoto(eventDate, utcToday)
                    LaunchedEffect(photoDate, exactPhoto, requestAllowed) {
                        if (exactPhoto == null && requestAllowed) model.loadDate(photoDate)
                    }
                    val presentation = calendarPhotoPresentation(
                        eventDate, exactPhoto, apodArchive, datePhotoStates[photoDate], utcToday
                    )
                    val photoState by remember(model, photoDate) { model.observeDateRefreshState(photoDate) }
                        .collectAsState(initial = RefreshState.Loading)
                    Column(
                        Modifier.fillMaxWidth().background(InkPanel, RoundedCornerShape(18.dp)).padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(if (event.hasExactTime) event.time.format(dateFormat) else event.time.format(dayFormat),
                            fontFamily = FontFamily.Monospace, style = MaterialTheme.typography.labelMedium, color = Tide)
                        Text(event.title, style = MaterialTheme.typography.titleLarge, color = Paper)
                        EventPhoto(presentation, eventDate, onOpenPhoto)
                        if (exactPhoto == null && photoState is RefreshState.Error && requestAllowed) {
                            Text(tr((photoState as RefreshState.Error).message), color = Mist)
                            TextButton(onClick = { model.loadDate(photoDate) }) { Text(tr("Повторить загрузку")) }
                        }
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
    }
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val wide = maxWidth >= 760.dp
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())
            .padding(horizontal = if (wide) 32.dp else 16.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)) {
            Text(tr("АСТАНА   /   КАЛЕНДАРЬ"), style = MaterialTheme.typography.labelMedium,
                fontFamily = FontFamily.Monospace, color = Tide, letterSpacing = 2.sp)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(tr("Ночное небо"), fontSize = if (wide) 44.sp else 32.sp, color = Paper,
                    fontFamily = FontFamily.Serif, modifier = Modifier.weight(1f))
                TextButton(onClick = { selectDate(today) }) { Text(tr("Сегодня")) }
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
            initialSelectedDateMillis = pickerMillis(pickerStartDate(month, selectedDay, today)),
            initialDisplayedMonthMillis = pickerMillis(month.atDay(1)),
            yearRange = CalendarYears
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    enabled = pickerState.selectedDateMillis != null,
                    onClick = {
                        pickerState.selectedDateMillis?.let { selectDate(pickerDate(it)) }
                        showDatePicker = false
                    }
                ) { Text(tr("Показать")) }
            },
            dismissButton = { TextButton(onClick = { showDatePicker = false }) { Text(tr("Отмена")) } }
        ) {
            DatePicker(
                state = pickerState,
                title = {
                    Column(Modifier.padding(start = 24.dp, top = 16.dp, end = 24.dp)) {
                        Text(tr("Выберите дату"), style = MaterialTheme.typography.labelLarge)
                        Text(tr("Нажмите на год для быстрого перехода"), style = MaterialTheme.typography.bodySmall)
                    }
                },
                headline = {
                    Text(
                        pickerState.selectedDateMillis?.let { pickerDate(it).format(dayFormat) }
                            ?: "Дата не выбрана",
                        style = MaterialTheme.typography.headlineSmall,
                        modifier = Modifier.padding(start = 24.dp, end = 8.dp)
                    )
                },
                showModeToggle = true
            )
        }
    }
}

@Composable
private fun EventPhoto(
    presentation: CalendarPhotoPresentation,
    eventDate: LocalDate,
    onOpenPhoto: (String) -> Unit
) {
    val entry = presentation.entry
    val requestedDate = eventDate.format(dayFormat)
    val statusText = when (presentation.status) {
        CalendarPhotoStatus.EXACT -> null
        CalendarPhotoStatus.LOADING -> "Снимок за $requestedDate загружается."
        CalendarPhotoStatus.UNAVAILABLE -> "Снимок за $requestedDate пока недоступен."
        CalendarPhotoStatus.FUTURE -> "Снимок за $requestedDate ещё не опубликован."
        CalendarPhotoStatus.BEFORE_APOD -> "На $requestedDate архива APOD ещё не существовало."
    }

    if (entry != null) {
        // Reuse the existing artwork renderer: local files, network images, video placeholders and errors.
        val publicationDate = runCatching { LocalDate.parse(entry.date).format(dayFormat) }.getOrDefault(entry.date)
        ApodArtwork(
            entry = entry,
            modifier = Modifier.fillMaxWidth().aspectRatio(16f / 9f)
                .clip(RoundedCornerShape(12.dp))
                .clickable(onClickLabel = "Открыть описание снимка") { onOpenPhoto(entry.date) }
        )
        Text(
            if (presentation.fromArchive) "Фото из архива NASA · $publicationDate"
            else if (entry.mediaType == "video") "Видео дня NASA · $publicationDate"
            else "Фото дня NASA · $publicationDate",
            color = Tide, style = MaterialTheme.typography.labelMedium
        )
        Text(entry.title, color = Paper, style = MaterialTheme.typography.bodyMedium)
        statusText?.let { Text(tr(it), color = Mist, style = MaterialTheme.typography.bodySmall) }
        if (presentation.status == CalendarPhotoStatus.LOADING) {
            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
        }
        TextButton(onClick = { onOpenPhoto(entry.date) }) { Text(tr("Открыть описание →")) }
    } else {
        Column(
            Modifier.fillMaxWidth().background(Color(0xff25373b), RoundedCornerShape(12.dp)).padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(tr(statusText ?: "Снимок пока недоступен."), color = Mist)
            if (presentation.status == CalendarPhotoStatus.LOADING) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            }
        }
    }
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
        Text(tr("Включить напоминания о событиях"))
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
    today: LocalDate,
    onDayClick: (LocalDate) -> Unit
) {
    val names = listOf("Пн", "Вт", "Ср", "Чт", "Пт", "Сб", "Вс")
    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
            names.forEach { name ->
                Text(name, textAlign = TextAlign.Center, color = Mist,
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
                    if (date == null) {
                        Spacer(Modifier.weight(1f).height(46.dp))
                    } else {
                        val selected = date == selectedDay
                        val hasEvent = date in eventDates
                        val isToday = date == today
                        val shape = RoundedCornerShape(12.dp)
                        Column(
                            modifier = Modifier.weight(1f).height(46.dp)
                                .clip(shape)
                                .background(if (selected) Tide else Color.Transparent)
                                .then(if (isToday) Modifier.border(1.dp, if (selected) InkPanel else Tide, shape) else Modifier)
                                .selectable(selected = selected, role = Role.Button, onClick = { onDayClick(date) })
                                .semantics {
                                    contentDescription = date.format(dayFormat) +
                                        (if (isToday) ", сегодня" else "") +
                                        (if (hasEvent) ", есть событие" else "")
                                },
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Text(number.toString(), color = if (selected) InkPanel else if (hasEvent) Tide else Paper,
                                style = MaterialTheme.typography.bodyMedium)
                            Spacer(Modifier.height(3.dp))
                            Box(Modifier.size(5.dp).background(
                                if (!hasEvent) Color.Transparent else if (selected) InkPanel else Tide, CircleShape))
                        }
                    }
                }
            }
        }
    }
}
