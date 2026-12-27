package com.ttulya.apod.ui

import android.content.Context
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.rememberCoroutineScope
import coil3.imageLoader
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

val LocalAtlasLanguage = staticCompositionLocalOf { "ru" }

private val kazakh = mapOf(
    "Сегодня" to "Бүгін", "Архив" to "Мұрағат", "Календарь" to "Күнтізбе", "Избранное" to "Таңдаулылар",
    "Атлас неба" to "Аспан атласы", "Обновить" to "Жаңарту", "Обновляем…" to "Жаңартылуда…",
    "Из фотоархива" to "Фото мұрағаттан", "Открыть публикацию" to "Жарияланымды ашу",
    "Убрать из избранного" to "Таңдаулылардан алып тастау", "В избранное" to "Таңдаулыларға қосу",
    "Фотоархив" to "Фото мұрағат", "Этот день в истории" to "Тарихтағы осы күн",
    "Снимки NASA за эту дату в разные годы" to "Осы күндегі NASA суреттері, әр жыл бойынша",
    "Поиск по дате или названию" to "Күні немесе атауы бойынша іздеу",
    "Архив пуст" to "Мұрағат бос", "Ничего не найдено" to "Ештеңе табылмады",
    "Открыть описание →" to "Сипаттаманы ашу →", "Повторить загрузку" to "Қайта жүктеу",
    "День и месяц · ДД.ММ" to "Күн мен ай · КК.АА", "Найти" to "Іздеу",
    "Показать более ранние годы" to "Ертерек жылдарды көрсету", "Открыть публикацию" to "Жарияланымды ашу",
    "Настройки" to "Баптаулар", "Язык интерфейса" to "Интерфейс тілі", "Уведомления" to "Хабарландырулар",
    "Ежедневное напоминание" to "Күнделікті еске салу", "Очистить кеш изображений" to "Суреттер кешін тазалау",
    "Назад" to "Артқа", "На весь экран" to "Толық экран", "Поделиться" to "Бөлісу",
    "Сохранить фото" to "Суретті сақтау", "Выбрать качество" to "Сапаны таңдау", "Фото" to "Сурет", "Видео" to "Бейне",
    "Выбрать дату" to "Күнді таңдау", "Показать" to "Көрсету", "Отмена" to "Бас тарту",
    "Все" to "Барлығы", "Луна" to "Ай", "Потоки" to "Ағындар", "Затмения" to "Тұтылулар", "Парады" to "Шерулер",
    "Сохранить" to "Сақтау", "Весь месяц" to "Бүкіл ай", "Ночное небо" to "Түнгі аспан",
    "Открыть видео NASA" to "NASA бейнесін ашу", "Добавить космический объект" to "Ғарыш нысанын қосу",
    "Фильтры" to "Сүзгілер", "Год" to "Жыл", "Месяц" to "Ай", "Доступно без интернета" to "Интернетсіз қолжетімді",
    "Только фотографии" to "Тек суреттер", "Только видео" to "Тек бейнелер", "Лента времени" to "Уақыт таспасы",
    "Загружаем…" to "Жүктелуде…", "Сохранено в галерею" to "Галереяға сақталды"
)

private val extraKazakh = mapOf(
    "Снимок за эту дату пока не загрузился" to "Бұл күннің суреті әлі жүктелмеді",
    "Проверьте интернет и попробуйте снова. В архиве есть другие фотографии NASA." to "Интернетті тексеріп, қайталап көріңіз. Мұрағатта басқа NASA суреттері бар.",
    "Загрузить снимок" to "Суретті жүктеу", "ПУБЛИКАЦИЯ ДНЯ" to "КҮН ЖАРИЯЛАНЫМЫ", "ИЗ АРХИВА NASA" to "NASA МҰРАҒАТЫНАН",
    "ИСТОРИЯ СНИМКА" to "СУРЕТ ТАРИХЫ", "ЛИЧНЫЙ АРХИВ" to "ЖЕКЕ МҰРАҒАТ",
    "Откройте «Сегодня» и загрузите снимок NASA. Он сохранится здесь." to "«Бүгін» бөлімінен NASA суретін жүктеңіз. Ол осында сақталады.",
    "Попробуйте другую дату или название." to "Басқа күнді немесе атауды іздеп көріңіз.",
    "Запись не найдена" to "Жазба табылмады", "Этого снимка пока нет в архиве." to "Бұл сурет мұрағатта әлі жоқ.",
    "Пока нет закладок" to "Белгіленгендер әзірге жоқ", "Откройте снимок и нажмите «В избранное». Сохранённые снимки появятся здесь." to "Суретті ашып, «Таңдаулыларға қосу» түймесін басыңыз. Сақталған суреттер осында көрінеді.",
    "Выбрать снимок" to "Суретті таңдау", "Фотографии NASA" to "NASA суреттері", "События и объекты" to "Оқиғалар мен нысандар",
    "В избранном" to "Таңдаулыларда", "В избранное" to "Таңдаулыларға қосу", "Сохранено" to "Сақталды",
    "Снимок недоступен" to "Сурет қолжетімсіз", "ВИДЕО" to "БЕЙНЕ", "ФОТО" to "СУРЕТ",
    "СОБЫТИЕ" to "ОҚИҒА", "ОБЪЕКТ" to "НЫСАН", "Источник" to "Дереккөз", "Убрать" to "Алып тастау",
    "Космический объект" to "Ғарыш нысаны", "+ Добавить космический объект" to "+ Ғарыш нысанын қосу",
    "Название" to "Атауы", "Описание" to "Сипаттама", "Назад" to "Артқа",
    "← Фотоархив" to "← Фото мұрағат", "← Архив" to "← Мұрағат", "← Назад" to "← Артқа",
    "Публикации NASA APOD за этот день и месяц в разные годы." to "Әр жылдағы осы күн мен айға арналған NASA APOD жарияланымдары.",
    "Введите дату в формате ДД.ММ, например 27.12." to "Күнді КК.АА пішімінде енгізіңіз, мысалы 27.12.",
    "NASA не вернула публикацию за эту дату." to "NASA бұл күнге жарияланым қайтармады.",
    "Повторить запрос" to "Сұрауды қайталау", "Запрашиваем NASA…" to "NASA деректері сұралуда…",
    "За выбранный день публикаций APOD ещё нет." to "Таңдалған күнге APOD жарияланымдары әзірге жоқ.",
    "Предыдущий месяц" to "Алдыңғы ай", "Следующий месяц" to "Келесі ай", "Есть событие" to "Оқиға бар",
    "Показаны события всего месяца" to "Айдың барлық оқиғалары көрсетілген", "События месяца" to "Ай оқиғалары",
    "Не удалось загрузить фазы Луны." to "Ай фазаларын жүктеу мүмкін болмады.",
    "Не удалось сохранить закладку." to "Белгіні сақтау мүмкін болмады.",
    "На выбранный день нет событий с текущим фильтром." to "Осы сүзгі бойынша таңдалған күнде оқиғалар жоқ.",
    "В этом месяце нет событий выбранного типа." to "Бұл айда таңдалған түрдегі оқиғалар жоқ.",
    "В расписании на этот месяц пока нет событий." to "Бұл айдың кестесінде әзірге оқиғалар жоқ.",
    "В закладках ✓" to "Белгіленген ✓", "Выберите дату" to "Күнді таңдаңыз", "Нажмите на год для быстрого перехода" to "Жылға өту үшін оны басыңыз",
    "Дата не выбрана" to "Күн таңдалмаған", "Открыть описание снимка" to "Сурет сипаттамасын ашу",
    "Снимок пока недоступен." to "Сурет әзірге қолжетімсіз.", "Включить напоминания о событиях" to "Оқиға туралы еске салуды қосу",
    "Не удалось сохранить фото" to "Суретті сақтау мүмкін болмады", "Не удалось загрузить фото. Проверьте интернет." to "Сурет жүктелмеді. Интернетті тексеріңіз.",
    "Публикаций на устройстве" to "Құрылғыдағы жарияланымдар"
)

private val notificationKazakh = mapOf(
    "Новые снимки NASA" to "NASA жаңа суреттері", "Астрономические события" to "Астрономиялық оқиғалар",
    "Нет соединения с NASA. Сохранённые снимки доступны в архиве." to "NASA желісіне қосылу мүмкін болмады. Сақталған суреттер мұрағатта қолжетімді.",
    "NASA долго не отвечает. Проверьте интернет и попробуйте снова." to "NASA ұзақ жауап бермей тұр. Интернетті тексеріп, қайталап көріңіз.",
    "NASA не приняла API-ключ. Проверьте NASA_API_KEY в настройках Gradle." to "NASA API кілтін қабылдамады. Gradle баптауларын тексеріңіз.",
    "NASA не нашла снимок за выбранную дату." to "NASA таңдалған күнге сурет таппады.",
    "NASA ограничила число запросов. Попробуйте позже." to "NASA сұраулар санын шектеді. Кейінірек қайталаңыз.",
    "Сервер NASA временно недоступен. Попробуйте позже." to "NASA сервері уақытша қолжетімсіз. Кейінірек қайталаңыз.",
    "NASA прислала пустые или неполные данные. Попробуйте позже." to "NASA бос немесе толық емес деректер жіберді. Кейінірек қайталаңыз.",
    "Не удалось обновить снимок. Попробуйте ещё раз." to "Суретті жаңарту мүмкін болмады. Қайталап көріңіз.",
    "▶ Видео" to "▶ Бейне", "▶ Видео NASA" to "▶ NASA бейнесі", "Выбрано" to "Таңдалды", "Сохранено" to "Сақталды",
    "Виджет NASA" to "NASA виджеті", "Показывайте снимок дня или сравнивайте один день в разных годах." to "Күн суретін көрсетіңіз немесе бір күнді әр жыл бойынша салыстырыңыз.",
    "Введите существующую дату." to "Дұрыс күнді енгізіңіз.",
    "Стрелки на виджете переключают годы. Для 29 февраля будут показаны только високосные годы." to "Виджеттегі көрсеткілер жылдарды ауыстырады. 29 ақпан үшін тек кібісе жылдар көрсетіледі."
)

private val translations = kazakh + extraKazakh + notificationKazakh

@Composable
fun tr(text: String): String {
    if (LocalAtlasLanguage.current != "kk") return text
    return translations[text] ?: listOf("Публикаций на устройстве", "Сохранено", "Выбрано").firstOrNull {
        text.startsWith("$it · ") || text.startsWith("$it: ")
    }?.let { (translations[it] ?: it) + text.removePrefix(it) } ?: text
}

class AtlasPreferences(context: Context) {
    private val prefs = context.getSharedPreferences("atlas_settings", Context.MODE_PRIVATE)
    var language by mutableStateOf(prefs.getString("language", "ru") ?: "ru")
        private set
    var reminders by mutableStateOf(prefs.getBoolean("daily_enabled", false))
        private set
    var minuteOfDay by mutableIntStateOf(prefs.getInt("daily_minute", 9 * 60))
        private set
    var newPhotos by mutableStateOf(prefs.getBoolean("new_photos", true))
        private set
    var events by mutableStateOf(prefs.getBoolean("event_notifications", true))
        private set
    fun setNotifications(photo: Boolean, enabled: Boolean) {
        if (photo) newPhotos = enabled else events = enabled
        prefs.edit().putBoolean(if (photo) "new_photos" else "event_notifications", enabled).apply()
    }
    fun changeLanguage(value: String) { language = value; prefs.edit().putString("language", value).apply() }
    fun setReminder(context: Context, enabled: Boolean, minute: Int = minuteOfDay) {
        reminders = enabled
        minuteOfDay = minute
        prefs.edit().putBoolean("daily_enabled", enabled).putInt("daily_minute", minute).apply()
        com.ttulya.apod.sync.DailyReminder.schedule(context, enabled, minute)
    }
}

@Composable
fun SettingsScreen(settings: AtlasPreferences, onBack: () -> Unit) {
    val context = androidx.compose.ui.platform.LocalContext.current
    var timeDialog by remember { mutableStateOf(false) }
    var cacheMessage by remember { mutableStateOf("") }
    var pendingPermission by remember { mutableStateOf("daily") }
    val scope = rememberCoroutineScope()
    val permission = androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.RequestPermission()
    ) { granted -> if (granted) when (pendingPermission) {
        "daily" -> settings.setReminder(context, true)
        "photo" -> settings.setNotifications(true, true)
        "event" -> settings.setNotifications(false, true)
    } }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)) {
        TextButton(onClick = onBack) { Text("← " + tr("Назад")) }
        Text(tr("Настройки"), style = MaterialTheme.typography.headlineLarge)
        Text(tr("Язык интерфейса"), style = MaterialTheme.typography.titleLarge)
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            listOf("ru" to "Русский", "kk" to "Қазақша").forEach { (code, name) ->
                FilterChip(selected = settings.language == code, onClick = { settings.changeLanguage(code) }, label = { Text(name) })
            }
        }
        HorizontalDivider()
        Text(tr("Уведомления"), style = MaterialTheme.typography.titleLarge)
        listOf(true to "Новые снимки NASA", false to "Астрономические события").forEach { (photo, label) ->
            Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                Text(tr(label), Modifier.weight(1f))
                Switch(checked = if (photo) settings.newPhotos else settings.events, onCheckedChange = { enabled ->
                    if (enabled && android.os.Build.VERSION.SDK_INT >= 33 &&
                        context.checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) != android.content.pm.PackageManager.PERMISSION_GRANTED) {
                        pendingPermission = if (photo) "photo" else "event"
                        permission.launch(android.Manifest.permission.POST_NOTIFICATIONS)
                    } else settings.setNotifications(photo, enabled)
                })
            }
        }
        Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
            Text(tr("Ежедневное напоминание"), Modifier.weight(1f))
            Switch(checked = settings.reminders, onCheckedChange = { enabled ->
                if (enabled && android.os.Build.VERSION.SDK_INT >= 33 &&
                    context.checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) != android.content.pm.PackageManager.PERMISSION_GRANTED)
                {
                    pendingPermission = "daily"
                    permission.launch(android.Manifest.permission.POST_NOTIFICATIONS)
                }
                else settings.setReminder(context, enabled)
            })
        }
        OutlinedButton(onClick = { timeDialog = true }) {
            Text("%02d:%02d".format(settings.minuteOfDay / 60, settings.minuteOfDay % 60))
        }
        HorizontalDivider()
        val imageFolder = java.io.File(context.cacheDir, "shared-images")
        val bytes = imageFolder.walkTopDown().filter { it.isFile }.sumOf { it.length() } +
            (context.imageLoader.diskCache?.size ?: 0L)
        Text("${bytes / 1024} KB", color = com.ttulya.apod.ui.theme.Atlas.mist)
        OutlinedButton(onClick = { scope.launch {
            withContext(Dispatchers.IO) {
                imageFolder.deleteRecursively()
                context.imageLoader.diskCache?.clear()
                context.imageLoader.memoryCache?.clear()
            }
            cacheMessage = if (settings.language == "kk") "Кеш тазаланды" else "Кеш очищен"
        } }) {
            Text(tr("Очистить кеш изображений"))
        }
        if (cacheMessage.isNotEmpty()) Text(cacheMessage)
    }
    if (timeDialog) {
        var hour by remember { mutableIntStateOf(settings.minuteOfDay / 60) }
        var minute by remember { mutableIntStateOf(settings.minuteOfDay % 60) }
        AlertDialog(onDismissRequest = { timeDialog = false }, title = { Text(tr("Ежедневное напоминание")) },
            text = { Column {
                Text("%02d:%02d".format(hour, minute))
                Slider(value = hour.toFloat(), onValueChange = { hour = it.toInt() }, valueRange = 0f..23f, steps = 22)
                Slider(value = minute.toFloat(), onValueChange = { minute = it.toInt() }, valueRange = 0f..59f, steps = 58)
            } }, confirmButton = { TextButton(onClick = {
                settings.setReminder(context, settings.reminders, hour * 60 + minute); timeDialog = false
            }) { Text(tr("Сохранить")) } }, dismissButton = { TextButton(onClick = { timeDialog = false }) { Text(tr("Отмена")) } })
    }
}
