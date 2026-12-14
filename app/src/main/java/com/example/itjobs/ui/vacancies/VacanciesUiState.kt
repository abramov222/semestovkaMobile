package com.example.itjobs.ui.vacancies

import com.example.itjobs.data.ErrorReason
import com.example.itjobs.domain.model.Grade
import com.example.itjobs.domain.model.SearchFilter
import com.example.itjobs.domain.model.SortOrder
import com.example.itjobs.domain.model.Vacancy

data class VacanciesUiState(
    val queryInput: String = "",
    val filter: SearchFilter = SearchFilter(),
    val vacancies: List<Vacancy> = emptyList(),
    val totalResults: Int = 0,
    val updatedAt: Long = 0L,
    val canLoadMore: Boolean = false,
    val isRefreshing: Boolean = false,
    val isLoadingMore: Boolean = false,
    val loadMoreFailed: Boolean = false,
    val isOffline: Boolean = false,
    val error: ErrorReason? = null
) {
    // Первая загрузка: в кэше по этому запросу ничего нет, а запрос уже идет.
    val isInitialLoading: Boolean get() = isRefreshing && vacancies.isEmpty()
}

sealed interface VacanciesEvent {
    data class QueryChanged(val text: String) : VacanciesEvent
    data object Search : VacanciesEvent
    data object ClearQuery : VacanciesEvent
    data class GradeSelected(val grade: Grade?) : VacanciesEvent
    data object RemoteToggled : VacanciesEvent
    data object WithSalaryToggled : VacanciesEvent
    data class SortSelected(val sort: SortOrder) : VacanciesEvent
    data object Refresh : VacanciesEvent
    data object LoadMore : VacanciesEvent
    data class FavoriteToggled(val vacancy: Vacancy) : VacanciesEvent
    data object ErrorShown : VacanciesEvent
}
