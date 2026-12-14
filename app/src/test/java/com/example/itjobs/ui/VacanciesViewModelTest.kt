package com.example.itjobs.ui

import androidx.lifecycle.SavedStateHandle
import com.example.itjobs.data.ErrorReason
import com.example.itjobs.data.NetworkMonitor
import com.example.itjobs.data.NetworkResult
import com.example.itjobs.data.repository.VacancyRepository
import com.example.itjobs.domain.model.Grade
import com.example.itjobs.domain.model.SearchFilter
import com.example.itjobs.domain.model.SearchPage
import com.example.itjobs.domain.model.Vacancy
import com.example.itjobs.domain.model.VacancyDetails
import com.example.itjobs.ui.vacancies.VacanciesEvent
import com.example.itjobs.ui.vacancies.VacanciesViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class VacanciesViewModelTest {

    private val repository = FakeVacancyRepository()
    private val network = FakeNetworkMonitor()

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun createViewModel(saved: SavedStateHandle = SavedStateHandle()) =
        VacanciesViewModel(repository, network, saved)

    @Test
    fun start_refreshesDefaultSearchAndShowsCachedList() = runTest {
        val viewModel = createViewModel()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }

        assertEquals(listOf(SearchFilter() to false), repository.refreshCalls)
        val state = viewModel.uiState.value
        assertEquals(2, state.vacancies.size)
        assertFalse(state.isRefreshing)
        assertNull(state.error)
    }

    @Test
    fun typingDoesNotSearchUntilSubmit() = runTest {
        val viewModel = createViewModel()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }

        viewModel.onEvent(VacanciesEvent.QueryChanged("kotlin"))
        assertEquals(1, repository.refreshCalls.size)
        assertEquals("kotlin", viewModel.uiState.value.queryInput)

        viewModel.onEvent(VacanciesEvent.Search)
        assertEquals("kotlin", repository.refreshCalls.last().first.query)
        assertEquals("kotlin", viewModel.uiState.value.filter.query)
    }

    @Test
    fun filterChange_startsNewSearch() = runTest {
        val viewModel = createViewModel()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }

        viewModel.onEvent(VacanciesEvent.GradeSelected(Grade.Junior))
        viewModel.onEvent(VacanciesEvent.RemoteToggled)

        val last = repository.refreshCalls.last().first
        assertEquals(Grade.Junior, last.grade)
        assertTrue(last.remoteOnly)
    }

    @Test
    fun pullToRefresh_forcesNetworkRequest() = runTest {
        val viewModel = createViewModel()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }

        viewModel.onEvent(VacanciesEvent.Refresh)

        assertTrue(repository.refreshCalls.last().second)
    }

    @Test
    fun networkError_isShownAndThenCleared() = runTest {
        repository.refreshResult = NetworkResult.Error(ErrorReason.NoConnection)
        network.online.value = false
        val viewModel = createViewModel()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }

        assertEquals(ErrorReason.NoConnection, viewModel.uiState.value.error)
        assertTrue(viewModel.uiState.value.isOffline)

        viewModel.onEvent(VacanciesEvent.ErrorShown)
        assertNull(viewModel.uiState.value.error)
    }

    @Test
    fun loadMoreFailure_isRemembered() = runTest {
        repository.nextPageResult = NetworkResult.Error(ErrorReason.Server)
        val viewModel = createViewModel()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }

        viewModel.onEvent(VacanciesEvent.LoadMore)

        assertTrue(viewModel.uiState.value.loadMoreFailed)
        assertFalse(viewModel.uiState.value.isLoadingMore)
    }

    @Test
    fun favoriteToggle_isSavedInRepository() = runTest {
        val viewModel = createViewModel()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }

        val vacancy = viewModel.uiState.value.vacancies.first()
        viewModel.onEvent(VacanciesEvent.FavoriteToggled(vacancy))

        assertTrue(viewModel.uiState.value.vacancies.first().isFavorite)
    }

    @Test
    fun appliedQuery_isRestoredFromSavedState() = runTest {
        val saved = SavedStateHandle(mapOf("query_input" to "java", "applied_query" to "java"))
        val viewModel = createViewModel(saved)
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }

        assertEquals("java", viewModel.uiState.value.queryInput)
        assertEquals("java", repository.refreshCalls.first().first.query)
    }
}

private class FakeNetworkMonitor : NetworkMonitor {
    val online = MutableStateFlow(true)
    override val isOnline: Flow<Boolean> = online
}

private class FakeVacancyRepository : VacancyRepository {

    val refreshCalls = mutableListOf<Pair<SearchFilter, Boolean>>()
    var refreshResult: NetworkResult<Unit> = NetworkResult.Success(Unit)
    var nextPageResult: NetworkResult<Unit> = NetworkResult.Success(Unit)

    private val favorites = MutableStateFlow(emptySet<Long>())
    private val vacancies = listOf(vacancy(1, "Android-разработчик"), vacancy(2, "Kotlin-разработчик"))

    override fun observeSearch(filter: SearchFilter): Flow<SearchPage> = favorites.map { ids ->
        SearchPage(
            vacancies = vacancies.map { it.copy(isFavorite = it.id in ids) },
            totalResults = 60,
            loadedPages = 1,
            totalPages = 3,
            updatedAt = 1L
        )
    }

    override suspend fun refresh(filter: SearchFilter, force: Boolean): NetworkResult<Unit> {
        refreshCalls += filter to force
        return refreshResult
    }

    override suspend fun loadNextPage(filter: SearchFilter): NetworkResult<Unit> = nextPageResult

    override fun observeVacancy(id: Long): Flow<Vacancy?> = flowOf(vacancies.find { it.id == id })

    override fun observeDetails(id: Long): Flow<VacancyDetails?> = emptyFlow()

    override suspend fun refreshDetails(id: Long): NetworkResult<Unit> = NetworkResult.Success(Unit)

    override fun observeFavorites(): Flow<List<Vacancy>> =
        favorites.map { ids -> vacancies.filter { it.id in ids } }

    override suspend fun setFavorite(id: Long, favorite: Boolean) {
        favorites.value = if (favorite) favorites.value + id else favorites.value - id
    }

    private fun vacancy(id: Long, title: String) = Vacancy(
        id = id,
        title = title,
        companyName = "Ромашка",
        companyLogoUrl = null,
        companyRating = null,
        grade = "Middle",
        isRemote = true,
        salary = null,
        predictedSalary = null,
        locations = listOf("Москва"),
        skills = listOf("Kotlin"),
        division = null,
        publishedTitle = null
    )
}
