package com.ttulya.apod.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.ttulya.apod.domain.ApodEntry
import com.ttulya.apod.domain.ApodRepository
import com.ttulya.apod.domain.SpaceBookmark
import java.io.IOException
import java.time.LocalDate
import java.time.ZoneId
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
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

    init { refresh() }

    fun observeByDate(date: String): Flow<ApodEntry?> = repository.observeByDate(date)

    fun loadDate(date: String) {
        // Preserve one request per date, but let the calendar distinguish loading from failure.
        if (_datePhotoStates.value.containsKey(date)) return
        _datePhotoStates.update { it + (date to DatePhotoLoadState.LOADING) }
        viewModelScope.launch {
            val result = repository.refreshByDate(date)
            val state = if (result.isSuccess) DatePhotoLoadState.READY else DatePhotoLoadState.UNAVAILABLE
            _datePhotoStates.update { it + (date to state) }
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
                _refreshState.value = RefreshState.Error(todayResult.exceptionOrNull()!!.userMessage())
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
            else RefreshState.Error(todayResult.exceptionOrNull()?.userMessage() ?: "Не удалось загрузить снимок NASA.")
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


    private fun Throwable.userMessage(): String = when (this) {
        is IOException -> "Не удалось связаться с NASA. Фотографии из архива доступны на устройстве."
        is HttpException -> "NASA временно не отвечает (код ${code()}). Попробуйте позже."
        else -> "Не удалось обновить снимок. Попробуйте ещё раз."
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
