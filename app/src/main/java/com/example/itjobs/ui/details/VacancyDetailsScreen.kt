package com.example.itjobs.ui.details

import android.content.Context
import android.content.Intent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.fromHtml
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.itjobs.R
import com.example.itjobs.data.ErrorReason
import com.example.itjobs.domain.model.Vacancy
import com.example.itjobs.domain.model.VacancyDetails
import com.example.itjobs.ui.AppViewModelProvider
import com.example.itjobs.ui.components.CompanyLogo
import com.example.itjobs.ui.components.FavoriteButton
import com.example.itjobs.ui.components.InfoRow
import com.example.itjobs.ui.components.InfoSection
import com.example.itjobs.ui.components.LoadingState
import com.example.itjobs.ui.components.OfflineBanner
import com.example.itjobs.ui.components.SalaryText
import com.example.itjobs.ui.components.StateMessage
import com.example.itjobs.ui.components.Tag
import com.example.itjobs.ui.components.messageRes

@Composable
fun VacancyDetailsScreen(
    onBack: () -> Unit,
    viewModel: VacancyDetailsViewModel = viewModel(factory = AppViewModelProvider.Factory)
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    VacancyDetailsContent(uiState = uiState, onEvent = viewModel::onEvent, onBack = onBack)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VacancyDetailsContent(
    uiState: VacancyDetailsUiState,
    onEvent: (VacancyDetailsEvent) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val uriHandler = LocalUriHandler.current
    val vacancy = uiState.vacancy

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(uiState.title, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back))
                    }
                },
                actions = {
                    if (vacancy != null) {
                        FavoriteButton(
                            isFavorite = vacancy.isFavorite,
                            onToggle = { onEvent(VacancyDetailsEvent.FavoriteToggled) }
                        )
                        IconButton(onClick = { shareVacancy(context, vacancy) }) {
                            Icon(Icons.Filled.Share, contentDescription = stringResource(R.string.share))
                        }
                    }
                }
            )
        }
    ) { padding ->
        Column(Modifier.padding(padding).fillMaxSize()) {
            OfflineBanner(visible = uiState.isOffline)
            if (uiState.isLoading && uiState.details != null) {
                LinearProgressIndicator(Modifier.fillMaxWidth())
            }
            when {
                vacancy == null && uiState.isLoading -> LoadingState()
                vacancy == null -> StateMessage(
                    icon = Icons.Outlined.ErrorOutline,
                    title = stringResource((uiState.error ?: ErrorReason.Unknown).messageRes()),
                    text = stringResource(R.string.details_no_description)
                ) {
                    Button(onClick = { onEvent(VacancyDetailsEvent.Retry) }) {
                        Text(stringResource(R.string.retry))
                    }
                }
                else -> DetailsBody(
                    vacancy = vacancy,
                    uiState = uiState,
                    onRetry = { onEvent(VacancyDetailsEvent.Retry) },
                    onOpenSite = { uriHandler.openUri(vacancy.url) }
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DetailsBody(
    vacancy: Vacancy,
    uiState: VacancyDetailsUiState,
    onRetry: () -> Unit,
    onOpenSite: () -> Unit
) {
    val details = uiState.details
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            CompanyLogo(name = vacancy.companyName, logoUrl = vacancy.companyLogoUrl, size = 56.dp)
            Spacer(Modifier.width(12.dp))
            Column {
                Text(vacancy.companyName, style = MaterialTheme.typography.titleMedium)
                vacancy.companyRating?.let {
                    Text(
                        text = stringResource(R.string.rating, it),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
        Spacer(Modifier.height(16.dp))
        Text(vacancy.title, style = MaterialTheme.typography.headlineSmall)
        Spacer(Modifier.height(8.dp))
        SalaryText(vacancy)

        HorizontalDivider(Modifier.padding(vertical = 12.dp))

        InfoSection(title = stringResource(R.string.details_conditions)) {
            vacancy.grade?.let { InfoRow(stringResource(R.string.details_grade), it) }
            InfoRow(
                stringResource(R.string.details_format),
                stringResource(if (vacancy.isRemote) R.string.remote_work else R.string.office_work)
            )
            if (vacancy.locations.isNotEmpty()) {
                InfoRow(stringResource(R.string.details_city), vacancy.locations.joinToString())
            }
            details?.employmentType?.let { InfoRow(stringResource(R.string.details_employment), employmentLabel(it)) }
            vacancy.publishedTitle?.let { InfoRow(stringResource(R.string.details_published), it) }
            details?.validThrough?.let { InfoRow(stringResource(R.string.details_valid_through), formatIsoDate(it)) }
        }

        if (vacancy.skills.isNotEmpty()) {
            InfoSection(title = stringResource(R.string.details_skills)) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    vacancy.skills.forEach { Tag(it) }
                }
            }
        }

        InfoSection(title = stringResource(R.string.details_description)) {
            DescriptionBlock(details = details, uiState = uiState, onRetry = onRetry)
        }

        Spacer(Modifier.height(16.dp))
        OutlinedButton(onClick = onOpenSite, modifier = Modifier.fillMaxWidth()) {
            Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(stringResource(R.string.open_in_browser))
        }
        Spacer(Modifier.height(8.dp))
        Text(
            text = stringResource(R.string.source_note),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun DescriptionBlock(details: VacancyDetails?, uiState: VacancyDetailsUiState, onRetry: () -> Unit) {
    when {
        details != null -> {
            val linkColor = MaterialTheme.colorScheme.primary
            // Описание приходит с сайта в HTML, Compose умеет превращать его в текст со ссылками.
            val text = remember(details.descriptionHtml, linkColor) {
                AnnotatedString.fromHtml(
                    htmlString = details.descriptionHtml,
                    linkStyles = TextLinkStyles(
                        style = SpanStyle(color = linkColor, textDecoration = TextDecoration.Underline)
                    )
                )
            }
            Text(text = text, style = MaterialTheme.typography.bodyMedium)
        }
        uiState.isLoading -> CircularProgressIndicator(Modifier.padding(8.dp))
        else -> Column {
            Text(
                text = stringResource(uiState.error?.messageRes() ?: R.string.details_no_description),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Button(onClick = onRetry, modifier = Modifier.padding(top = 8.dp)) {
                Text(stringResource(R.string.retry))
            }
        }
    }
}

private fun employmentLabel(type: String): String = when (type.uppercase()) {
    "FULL_TIME" -> "Полный рабочий день"
    "PART_TIME" -> "Неполный рабочий день"
    "CONTRACTOR" -> "Проектная работа"
    "INTERN" -> "Стажировка"
    else -> type
}

// Сайт отдает дату в формате ISO (2027-01-09T12:00:00+03:00), показываем ее как 09.01.2027.
private fun formatIsoDate(value: String): String {
    val parts = value.take(10).split("-")
    return if (parts.size == 3) parts.reversed().joinToString(".") else value
}

private fun shareVacancy(context: Context, vacancy: Vacancy) {
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, "${vacancy.title}, ${vacancy.companyName}\n${vacancy.url}")
    }
    context.startActivity(Intent.createChooser(intent, null))
}
