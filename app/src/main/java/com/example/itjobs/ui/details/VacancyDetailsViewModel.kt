package com.example.itjobs.ui.details

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.example.itjobs.data.ErrorReason
import com.example.itjobs.data.NetworkMonitor
import com.example.itjobs.data.NetworkResult
import com.example.itjobs.data.repository.VacancyRepository
import com.example.itjobs.domain.model.Vacancy
import com.example.itjobs.domain.model.VacancyDetails
import com.example.itjobs.ui.navigation.VacancyDetailsRoute
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class VacancyDetailsUiState(
    val title: String = "",
    val vacancy: Vacancy? = null,
    val details: VacancyDetails? = null,
    val isLoading: Boolean = false,
    val isOffline: Boolean = false,
    val error: ErrorReason? = null
)

sealed interface VacancyDetailsEvent {
    data object FavoriteToggled : VacancyDetailsEvent
    data object Retry : VacancyDetailsEvent
}

class VacancyDetailsViewModel(
    private val repository: VacancyRepository,
    networkMonitor: NetworkMonitor,
    savedStateHandle: SavedStateHandle
) : ViewModel() {

    // Аргументы маршрута достаются типобезопасно, без ручного разбора строк.
    private val route = savedStateHandle.toRoute<VacancyDetailsRoute>()

    private val isLoading = MutableStateFlow(false)
    private val error = MutableStateFlow<ErrorReason?>(null)

    val uiState: StateFlow<VacancyDetailsUiState> = combine(
        repository.observeVacancy(route.id),
        repository.observeDetails(route.id),
        isLoading,
        error,
        networkMonitor.isOnline
    ) { vacancy, details, loading, error, online ->
        VacancyDetailsUiState(
            title = vacancy?.title ?: route.title,
            vacancy = vacancy,
            details = details,
            isLoading = loading,
            isOffline = !online,
            error = error
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = VacancyDetailsUiState(title = route.title, isLoading = true)
    )

    init {
        loadDetails()
    }

    fun onEvent(event: VacancyDetailsEvent) {
        when (event) {
            VacancyDetailsEvent.FavoriteToggled -> viewModelScope.launch {
                val vacancy = uiState.value.vacancy ?: return@launch
                repository.setFavorite(vacancy.id, !vacancy.isFavorite)
            }
            VacancyDetailsEvent.Retry -> loadDetails()
        }
    }

    // Сохраненное описание показывается сразу, а запрос к сайту его обновляет.
    private fun loadDetails() {
        if (isLoading.value) return
        viewModelScope.launch {
            isLoading.value = true
            error.value = null
            val result = repository.refreshDetails(route.id)
            error.update { (result as? NetworkResult.Error)?.reason }
            isLoading.value = false
        }
    }
}
