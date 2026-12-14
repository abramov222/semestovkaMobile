package com.example.itjobs.ui.favorites

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.itjobs.R
import com.example.itjobs.domain.model.Vacancy
import com.example.itjobs.ui.AppViewModelProvider
import com.example.itjobs.ui.components.FavoriteButton
import com.example.itjobs.ui.components.LoadingState
import com.example.itjobs.ui.components.StateMessage
import com.example.itjobs.ui.components.VacancyCard

@Composable
fun FavoritesScreen(
    onVacancyClick: (Vacancy) -> Unit,
    viewModel: FavoritesViewModel = viewModel(factory = AppViewModelProvider.Factory)
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    FavoritesContent(uiState = uiState, onEvent = viewModel::onEvent, onVacancyClick = onVacancyClick)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FavoritesContent(
    uiState: FavoritesUiState,
    onEvent: (FavoritesEvent) -> Unit,
    onVacancyClick: (Vacancy) -> Unit
) {
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current

    // После удаления даем пару секунд, чтобы вернуть вакансию обратно.
    LaunchedEffect(uiState.lastRemoved) {
        if (uiState.lastRemoved == null) return@LaunchedEffect
        val result = snackbarHostState.showSnackbar(
            message = context.getString(R.string.removed_from_favorites),
            actionLabel = context.getString(R.string.undo),
            duration = SnackbarDuration.Short
        )
        onEvent(if (result == SnackbarResult.ActionPerformed) FavoritesEvent.UndoRemove else FavoritesEvent.RemovedShown)
    }

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal),
        topBar = { TopAppBar(title = { Text(stringResource(R.string.tab_favorites)) }) },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { padding ->
        Box(Modifier.padding(padding).fillMaxSize()) {
            when {
                uiState.isLoading -> LoadingState()
                uiState.favorites.isEmpty() -> StateMessage(
                    icon = Icons.Outlined.StarOutline,
                    title = stringResource(R.string.empty_favorites_title),
                    text = stringResource(R.string.empty_favorites_text)
                )
                else -> LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(uiState.favorites, key = { it.id }) { vacancy ->
                        SwipeToRemove(
                            onRemove = { onEvent(FavoritesEvent.Remove(vacancy)) },
                            modifier = Modifier.animateItem()
                        ) {
                            VacancyCard(vacancy = vacancy, onClick = { onVacancyClick(vacancy) }) {
                                FavoriteButton(
                                    isFavorite = true,
                                    onToggle = { onEvent(FavoritesEvent.Remove(vacancy)) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

// Обертка над карточкой: свайп в любую сторону убирает вакансию из избранного.
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SwipeToRemove(
    onRemove: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val state = rememberSwipeToDismissBoxState()
    SwipeToDismissBox(
        state = state,
        modifier = modifier,
        onDismiss = { onRemove() },
        backgroundContent = {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(CardDefaults.shape)
                    .background(MaterialTheme.colorScheme.errorContainer)
                    .padding(horizontal = 24.dp),
                contentAlignment = if (state.dismissDirection == SwipeToDismissBoxValue.StartToEnd) {
                    Alignment.CenterStart
                } else {
                    Alignment.CenterEnd
                }
            ) {
                Icon(
                    Icons.Outlined.Delete,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onErrorContainer
                )
            }
        }
    ) {
        content()
    }
}
