package com.ttulya.apod.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.ttulya.apod.domain.ApodEntry
import com.ttulya.apod.domain.ApodRepository
import com.ttulya.apod.domain.SpaceBookmark
import com.ttulya.apod.remote.ApodResponseException
import com.google.gson.JsonParseException
import java.io.IOException
import java.net.SocketTimeoutException
import java.time.LocalDate
import java.time.ZoneId
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import retrofit2.HttpException

sealed interface RefreshState {
    data object Loading : RefreshState
    data object Ready : RefreshState
    data class Error(val message: String) : RefreshState
}

// UI-only state of a single APOD date request; the repository still owns the data.
enum class DatePhotoLoadState { LOADING, READY, UNAVAILABLE }

class ApodViewModel(private val repository: ApodRepository) : ViewModel() {
    val archive: StateFlow<List<ApodEntry>> = repository.observeArchive()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val favorites: StateFlow<List<ApodEntry>> = repository.observeFavorites()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val bookmarks: StateFlow<List<SpaceBookmark>> = repository.observeBookmarks()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _refreshState = MutableStateFlow<RefreshState>(RefreshState.Loading)
    val refreshState: StateFlow<RefreshState> = _refreshState

    private var refreshStarted = false
    private val _datePhotoStates = MutableStateFlow<Map<String, DatePhotoLoadState>>(emptyMap())
    val datePhotoStates = _datePhotoStates.asStateFlow()
    private val _dateRefreshStates = MutableStateFlow<Map<String, RefreshState>>(emptyMap())
    private val dateRequestSlots = Semaphore(2)

    init { refresh() }

    fun observeByDate(date: String): Flow<ApodEntry?> = repository.observeByDate(date)

    fun observeDateRefreshState(date: String): Flow<RefreshState> = _dateRefreshStates
        .map { it[date] ?: RefreshState.Loading }
        .distinctUntilChanged()

    fun loadDate(date: String) {
        // Keep successful results cached, while allowing a failed date to be retried.
        val current = _datePhotoStates.value[date]
        if (current == DatePhotoLoadState.LOADING || current == DatePhotoLoadState.READY) return
        _datePhotoStates.update { it + (date to DatePhotoLoadState.LOADING) }
        _dateRefreshStates.update { it + (date to RefreshState.Loading) }
        viewModelScope.launch {
            val result = dateRequestSlots.withPermit { repository.refreshByDate(date) }
            if (result.isSuccess) {
                _datePhotoStates.update { it + (date to DatePhotoLoadState.READY) }
                _dateRefreshStates.update { it + (date to RefreshState.Ready) }
            } else {
                val error = result.exceptionOrNull()
                _datePhotoStates.update { it + (date to DatePhotoLoadState.UNAVAILABLE) }
                _dateRefreshStates.update {
                    it + (date to RefreshState.Error(error?.toApodUserMessage() ?: "Не удалось загрузить снимок NASA."))
                }
            }
        }
    }

    fun refresh() {
        if (_refreshState.value == RefreshState.Loading && refreshStarted) return
        refreshStarted = true
        _refreshState.value = RefreshState.Loading
        viewModelScope.launch {
            val today = LocalDate.now(ZoneId.of("Asia/Almaty"))
            val todayResult = repository.refreshToday()
            if (todayResult.isSuccess) {
                _refreshState.value = RefreshState.Ready
                return@launch
            }
            if (todayResult.exceptionOrNull() is IOException) {
                _refreshState.value = RefreshState.Error(todayResult.exceptionOrNull()!!.toApodUserMessage())
                return@launch
            }
            var fallbackResult: Result<Unit>? = null
            for (yearsAgo in 1..20) {
                val date = today.minusYears(yearsAgo.toLong())
                val result = repository.refreshByDate(date.toString())
                if (result.isSuccess) {
                    fallbackResult = result
                    break
                }
                fallbackResult = result
                if (result.exceptionOrNull() is IOException) break
            }
            _refreshState.value = if (fallbackResult?.isSuccess == true) RefreshState.Ready
            else RefreshState.Error(todayResult.exceptionOrNull()?.toApodUserMessage() ?: "Не удалось загрузить снимок NASA.")
        }
    }

    fun setFavorite(date: String, favorite: Boolean) {
        viewModelScope.launch { repository.setFavorite(date, favorite) }
    }

    fun saveBookmark(bookmark: SpaceBookmark) {
        viewModelScope.launch { repository.saveBookmark(bookmark) }
    }

    fun removeBookmark(id: String) {
        viewModelScope.launch { repository.removeBookmark(id) }
    }


    companion object {
        fun factory(repository: ApodRepository): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    require(modelClass.isAssignableFrom(ApodViewModel::class.java))
                    return ApodViewModel(repository) as T
                }
            }
    }
}

internal fun Throwable.toApodUserMessage(): String = when (this) {
        is HttpException -> when (code()) {
            400 -> "NASA не приняла выбранную дату. Проверьте дату и попробуйте снова."
            401, 403 -> "NASA не приняла API-ключ. Проверьте NASA_API_KEY в настройках Gradle."
            404 -> "NASA не нашла снимок за выбранную дату."
            429 -> "NASA ограничила число запросов. Попробуйте позже."
            in 500..599 -> "Сервер NASA временно недоступен. Попробуйте позже."
            else -> "NASA ответила ошибкой (${code()}). Попробуйте позже."
        }
        is SocketTimeoutException -> "NASA долго не отвечает. Проверьте интернет и попробуйте снова."
        is ApodResponseException, is JsonParseException -> "NASA прислала пустые или неполные данные. Попробуйте позже."
        is IOException -> "Нет соединения с NASA. Сохранённые снимки доступны в архиве."
        is IllegalArgumentException -> "Для этой даты снимок NASA недоступен. Выберите дату с 16 июня 1995 года по сегодняшний день."
        else -> "Не удалось обновить снимок. Попробуйте ещё раз."
}
