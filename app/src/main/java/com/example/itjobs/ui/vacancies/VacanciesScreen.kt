package com.example.itjobs.ui.vacancies

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.SearchOff
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.itjobs.R
import com.example.itjobs.domain.model.Grade
import com.example.itjobs.domain.model.SortOrder
import com.example.itjobs.domain.model.Vacancy
import com.example.itjobs.ui.AppViewModelProvider
import com.example.itjobs.ui.components.FavoriteButton
import com.example.itjobs.ui.components.LoadingState
import com.example.itjobs.ui.components.OfflineBanner
import com.example.itjobs.ui.components.StateMessage
import com.example.itjobs.ui.components.VacancyCard
import com.example.itjobs.ui.components.messageRes
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter
import java.text.DateFormat
import java.util.Date

@Composable
fun VacanciesScreen(
    onVacancyClick: (Vacancy) -> Unit,
    viewModel: VacanciesViewModel = viewModel(factory = AppViewModelProvider.Factory)
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    VacanciesContent(
        uiState = uiState,
        onEvent = viewModel::onEvent,
        onVacancyClick = onVacancyClick
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VacanciesContent(
    uiState: VacanciesUiState,
    onEvent: (VacanciesEvent) -> Unit,
    onVacancyClick: (Vacancy) -> Unit
) {
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current

    // Если список уже есть, ошибка обновления показывается снекбаром поверх него.
    // Если список пуст, ее показывает заглушка на весь экран.
    LaunchedEffect(uiState.error, uiState.vacancies.isEmpty()) {
        val error = uiState.error
        if (error != null && uiState.vacancies.isNotEmpty()) {
            snackbarHostState.showSnackbar(context.getString(error.messageRes()))
            onEvent(VacanciesEvent.ErrorShown)
        }
    }

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal),
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { padding ->
        Column(Modifier.padding(padding).fillMaxSize()) {
            SearchField(
                value = uiState.queryInput,
                onValueChange = { onEvent(VacanciesEvent.QueryChanged(it)) },
                onSearch = { onEvent(VacanciesEvent.Search) },
                onClear = { onEvent(VacanciesEvent.ClearQuery) }
            )
            FilterRow(uiState = uiState, onEvent = onEvent)
            OfflineBanner(visible = uiState.isOffline)
            PullToRefreshBox(
                isRefreshing = uiState.isRefreshing && uiState.vacancies.isNotEmpty(),
                onRefresh = { onEvent(VacanciesEvent.Refresh) },
                modifier = Modifier.fillMaxSize()
            ) {
                when {
                    uiState.isInitialLoading -> LoadingState()
                    uiState.vacancies.isEmpty() -> EmptyOrError(uiState = uiState, onEvent = onEvent)
                    else -> VacancyList(
                        uiState = uiState,
                        onEvent = onEvent,
                        onVacancyClick = onVacancyClick,
                        resultsLabel = resultsLabel(uiState)
                    )
                }
            }
        }
    }
}

@Composable
private fun resultsLabel(uiState: VacanciesUiState): String {
    val found = stringResource(R.string.found_count, uiState.totalResults)
    if (uiState.updatedAt == 0L) return found
    val time = remember(uiState.updatedAt) {
        DateFormat.getTimeInstance(DateFormat.SHORT).format(Date(uiState.updatedAt))
    }
    return found + " · " + stringResource(R.string.updated_at, time)
}

@Composable
private fun SearchField(
    value: String,
    onValueChange: (String) -> Unit,
    onSearch: () -> Unit,
    onClear: () -> Unit
) {
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        placeholder = {
            Text(stringResource(R.string.search_hint), maxLines = 1, overflow = TextOverflow.Ellipsis)
        },
        leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
        trailingIcon = {
            if (value.isNotEmpty()) {
                IconButton(onClick = onClear) {
                    Icon(Icons.Filled.Close, contentDescription = stringResource(R.string.search_clear))
                }
            }
        },
        singleLine = true,
        shape = MaterialTheme.shapes.extraLarge,
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        keyboardActions = KeyboardActions(onSearch = {
            keyboardController?.hide()
            focusManager.clearFocus()
            onSearch()
        })
    )
}

@Composable
private fun FilterRow(uiState: VacanciesUiState, onEvent: (VacanciesEvent) -> Unit) {
    val filter = uiState.filter
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        FilterChip(
            selected = filter.remoteOnly,
            onClick = { onEvent(VacanciesEvent.RemoteToggled) },
            label = { Text(stringResource(R.string.filter_remote)) },
            leadingIcon = selectedIcon(filter.remoteOnly)
        )
        FilterChip(
            selected = filter.withSalary,
            onClick = { onEvent(VacanciesEvent.WithSalaryToggled) },
            label = { Text(stringResource(R.string.filter_with_salary)) },
            leadingIcon = selectedIcon(filter.withSalary)
        )
        DropdownChip(
            label = filter.grade?.title ?: stringResource(R.string.filter_grade_any),
            selected = filter.grade != null,
            options = listOf<Grade?>(null) + Grade.entries,
            optionLabel = { it?.title ?: stringResource(R.string.filter_grade_any) },
            onSelect = { onEvent(VacanciesEvent.GradeSelected(it)) }
        )
        DropdownChip(
            label = filter.sort.title,
            selected = filter.sort != SortOrder.Relevance,
            options = SortOrder.entries,
            optionLabel = { it.title },
            onSelect = { onEvent(VacanciesEvent.SortSelected(it)) }
        )
    }
}

private fun selectedIcon(selected: Boolean): (@Composable () -> Unit)? =
    if (selected) {
        { Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.padding(0.dp)) }
    } else {
        null
    }

// Чип, по нажатию на который открывается список вариантов.
@Composable
private fun <T> DropdownChip(
    label: String,
    selected: Boolean,
    options: List<T>,
    optionLabel: @Composable (T) -> String,
    onSelect: (T) -> Unit
) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    Box {
        FilterChip(
            selected = selected,
            onClick = { expanded = true },
            label = { Text(label) },
            trailingIcon = {
                Icon(
                    Icons.Filled.ArrowDropDown,
                    contentDescription = null,
                    modifier = Modifier.padding(0.dp)
                )
            },
            colors = FilterChipDefaults.filterChipColors()
        )
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            options.forEach { option ->
                DropdownMenuItem(
                    text = { Text(optionLabel(option)) },
                    onClick = {
                        expanded = false
                        onSelect(option)
                    }
                )
            }
        }
    }
}

@Composable
private fun EmptyOrError(uiState: VacanciesUiState, onEvent: (VacanciesEvent) -> Unit) {
    val retry: @Composable () -> Unit = {
        Button(onClick = { onEvent(VacanciesEvent.Refresh) }) {
            Text(stringResource(R.string.retry))
        }
    }
    val error = uiState.error
    // Box со скроллом нужен, чтобы pull-to-refresh работал и на пустом экране.
    LazyColumn(Modifier.fillMaxSize()) {
        item {
            Box(Modifier.fillParentMaxSize()) {
                when {
                    uiState.isOffline -> StateMessage(
                        icon = Icons.Outlined.CloudOff,
                        title = stringResource(R.string.empty_offline_title),
                        text = stringResource(R.string.empty_offline_text),
                        action = retry
                    )
                    error != null -> StateMessage(
                        icon = Icons.Outlined.ErrorOutline,
                        title = stringResource(error.messageRes()),
                        text = stringResource(R.string.empty_offline_text),
                        action = retry
                    )
                    else -> StateMessage(
                        icon = Icons.Outlined.SearchOff,
                        title = stringResource(R.string.empty_search_title),
                        text = stringResource(R.string.empty_search_text)
                    )
                }
            }
        }
    }
}

@Composable
private fun VacancyList(
    uiState: VacanciesUiState,
    onEvent: (VacanciesEvent) -> Unit,
    onVacancyClick: (Vacancy) -> Unit,
    resultsLabel: String
) {
    val listState = rememberLazyListState()
    LoadMoreTrigger(listState = listState, uiState = uiState, onLoadMore = { onEvent(VacanciesEvent.LoadMore) })

    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "header") {
            Text(
                text = resultsLabel,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        items(uiState.vacancies, key = { it.id }) { vacancy ->
            VacancyCard(
                vacancy = vacancy,
                onClick = { onVacancyClick(vacancy) },
                modifier = Modifier.animateItem()
            ) {
                FavoriteButton(
                    isFavorite = vacancy.isFavorite,
                    onToggle = { onEvent(VacanciesEvent.FavoriteToggled(vacancy)) }
                )
            }
        }
        if (uiState.isLoadingMore || uiState.loadMoreFailed) {
            item(key = "footer") {
                Box(Modifier.fillMaxWidth().padding(8.dp), contentAlignment = Alignment.Center) {
                    if (uiState.isLoadingMore) {
                        CircularProgressIndicator()
                    } else {
                        TextButton(onClick = { onEvent(VacanciesEvent.LoadMore) }) {
                            Text(stringResource(R.string.load_more_error))
                        }
                    }
                }
            }
        }
    }
}

// Следующая страница запрашивается, когда до конца списка остается несколько карточек.
@Composable
private fun LoadMoreTrigger(listState: LazyListState, uiState: VacanciesUiState, onLoadMore: () -> Unit) {
    val currentState by rememberUpdatedState(uiState)
    val currentOnLoadMore by rememberUpdatedState(onLoadMore)
    val nearEnd by remember {
        derivedStateOf {
            val info = listState.layoutInfo
            val lastVisible = info.visibleItemsInfo.lastOrNull()?.index ?: 0
            info.totalItemsCount > 0 && lastVisible >= info.totalItemsCount - LOAD_MORE_THRESHOLD
        }
    }
    LaunchedEffect(listState) {
        snapshotFlow { nearEnd }
            .distinctUntilChanged()
            .filter { it }
            .collect {
                val state = currentState
                if (state.canLoadMore && !state.isLoadingMore && !state.loadMoreFailed && !state.isOffline) {
                    currentOnLoadMore()
                }
            }
    }
}

private const val LOAD_MORE_THRESHOLD = 5
