package com.ttulya.apod.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.ttulya.apod.domain.ApodEntry
import com.ttulya.apod.domain.ApodRepository
import com.ttulya.apod.domain.SpaceBookmark
import java.io.IOException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import retrofit2.HttpException

sealed interface RefreshState {
    data object Loading : RefreshState
    data object Ready : RefreshState
    data class Error(val message: String) : RefreshState
}

class ApodViewModel(private val repository: ApodRepository) : ViewModel() {
    val archive: StateFlow<List<ApodEntry>> = repository.observeArchive()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val favorites: StateFlow<List<ApodEntry>> = repository.observeFavorites()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val bookmarks: StateFlow<List<SpaceBookmark>> = repository.observeBookmarks()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _refreshState = MutableStateFlow<RefreshState>(RefreshState.Loading)
    val refreshState: StateFlow<RefreshState> = _refreshState

    init { refresh() }

    fun observeByDate(date: String): Flow<ApodEntry?> = repository.observeByDate(date)

    fun refresh() {
        if (_refreshState.value == RefreshState.Loading && refreshStarted) return
        refreshStarted = true
        _refreshState.value = RefreshState.Loading
        viewModelScope.launch {
            _refreshState.value = repository.refreshToday().fold(
                onSuccess = { RefreshState.Ready },
                onFailure = { error -> RefreshState.Error(error.userMessage()) }
            )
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

    private var refreshStarted = false

    private fun Throwable.userMessage(): String = when (this) {
        is IOException -> "Нет соединения с интернетом. Сохранённые снимки доступны в архиве."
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
