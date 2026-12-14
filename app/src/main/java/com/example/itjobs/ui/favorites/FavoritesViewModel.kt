package com.example.itjobs.ui.favorites

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.itjobs.data.repository.VacancyRepository
import com.example.itjobs.domain.model.Vacancy
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class FavoritesUiState(
    val favorites: List<Vacancy> = emptyList(),
    val isLoading: Boolean = true,
    val lastRemoved: Vacancy? = null
)

sealed interface FavoritesEvent {
    data class Remove(val vacancy: Vacancy) : FavoritesEvent
    data object UndoRemove : FavoritesEvent
    data object RemovedShown : FavoritesEvent
}

class FavoritesViewModel(private val repository: VacancyRepository) : ViewModel() {

    private val lastRemoved = MutableStateFlow<Vacancy?>(null)

    val uiState: StateFlow<FavoritesUiState> = combine(
        repository.observeFavorites(),
        lastRemoved
    ) { favorites, removed ->
        FavoritesUiState(favorites = favorites, isLoading = false, lastRemoved = removed)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = FavoritesUiState()
    )

    fun onEvent(event: FavoritesEvent) {
        when (event) {
            is FavoritesEvent.Remove -> viewModelScope.launch {
                repository.setFavorite(event.vacancy.id, false)
                lastRemoved.value = event.vacancy
            }
            FavoritesEvent.UndoRemove -> viewModelScope.launch {
                val vacancy = lastRemoved.value ?: return@launch
                lastRemoved.value = null
                repository.setFavorite(vacancy.id, true)
            }
            FavoritesEvent.RemovedShown -> lastRemoved.value = null
        }
    }
}
