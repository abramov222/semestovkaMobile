package com.example.itjobs.ui.vacancies

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.itjobs.data.ErrorReason
import com.example.itjobs.data.NetworkMonitor
import com.example.itjobs.data.NetworkResult
import com.example.itjobs.data.repository.VacancyRepository
import com.example.itjobs.domain.model.SearchFilter
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class VacanciesViewModel(
    private val repository: VacancyRepository,
    networkMonitor: NetworkMonitor,
    private val savedStateHandle: SavedStateHandle
) : ViewModel() {

    // Текст в поле ввода и примененный фильтр хранятся раздельно:
    // запрос уходит на сервер только по кнопке поиска, а не на каждую букву.
    private val queryInput = savedStateHandle.getStateFlow(KEY_QUERY_INPUT, "")
    private val filter = MutableStateFlow(
        SearchFilter(query = savedStateHandle[KEY_APPLIED_QUERY] ?: "")
    )
    private val requestState = MutableStateFlow(RequestState())
    private var loadMoreJob: Job? = null

    @OptIn(ExperimentalCoroutinesApi::class)
    private val page = filter.flatMapLatest { current ->
        repository.observeSearch(current).map { current to it }
    }

    val uiState: StateFlow<VacanciesUiState> = combine(
        queryInput,
        page,
        requestState,
        networkMonitor.isOnline
    ) { input, (pageFilter, page), request, online ->
        VacanciesUiState(
            queryInput = input,
            filter = pageFilter,
            vacancies = page.vacancies,
            totalResults = page.totalResults,
            updatedAt = page.updatedAt,
            canLoadMore = page.canLoadMore,
            isRefreshing = request.isRefreshing,
            isLoadingMore = request.isLoadingMore,
            loadMoreFailed = request.loadMoreFailed,
            isOffline = !online,
            error = request.error
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = VacanciesUiState(queryInput = queryInput.value, filter = filter.value)
    )

    init {
        // При каждой смене фильтра сначала показывается кэш, потом идет запрос в сеть.
        // collectLatest отменяет старый запрос, если пользователь успел сменить фильтр.
        viewModelScope.launch {
            filter.collectLatest { refresh(it, force = false) }
        }
    }

    fun onEvent(event: VacanciesEvent) {
        when (event) {
            is VacanciesEvent.QueryChanged -> savedStateHandle[KEY_QUERY_INPUT] = event.text
            VacanciesEvent.Search -> applyQuery(queryInput.value)
            VacanciesEvent.ClearQuery -> {
                savedStateHandle[KEY_QUERY_INPUT] = ""
                applyQuery("")
            }
            is VacanciesEvent.GradeSelected -> filter.update { it.copy(grade = event.grade) }
            VacanciesEvent.RemoteToggled -> filter.update { it.copy(remoteOnly = !it.remoteOnly) }
            VacanciesEvent.WithSalaryToggled -> filter.update { it.copy(withSalary = !it.withSalary) }
            is VacanciesEvent.SortSelected -> filter.update { it.copy(sort = event.sort) }
            VacanciesEvent.Refresh -> viewModelScope.launch { refresh(filter.value, force = true) }
            VacanciesEvent.LoadMore -> loadMore()
            is VacanciesEvent.FavoriteToggled -> viewModelScope.launch {
                repository.setFavorite(event.vacancy.id, !event.vacancy.isFavorite)
            }
            VacanciesEvent.ErrorShown -> requestState.update { it.copy(error = null) }
        }
    }

    private fun applyQuery(query: String) {
        val trimmed = query.trim()
        savedStateHandle[KEY_APPLIED_QUERY] = trimmed
        filter.update { it.copy(query = trimmed) }
    }

    private suspend fun refresh(current: SearchFilter, force: Boolean) {
        loadMoreJob?.cancel()
        requestState.update { RequestState(isRefreshing = true) }
        val result = repository.refresh(current, force)
        requestState.update {
            it.copy(
                isRefreshing = false,
                error = (result as? NetworkResult.Error)?.reason
            )
        }
    }

    private fun loadMore() {
        val state = requestState.value
        if (state.isRefreshing || state.isLoadingMore) return
        loadMoreJob = viewModelScope.launch {
            requestState.update { it.copy(isLoadingMore = true, loadMoreFailed = false) }
            val result = repository.loadNextPage(filter.value)
            requestState.update {
                it.copy(isLoadingMore = false, loadMoreFailed = result is NetworkResult.Error)
            }
        }
    }

    private data class RequestState(
        val isRefreshing: Boolean = false,
        val isLoadingMore: Boolean = false,
        val loadMoreFailed: Boolean = false,
        val error: ErrorReason? = null
    )

    private companion object {
        const val KEY_QUERY_INPUT = "query_input"
        const val KEY_APPLIED_QUERY = "applied_query"
    }
}
