package com.udarasa.app.ui.history

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.udarasa.app.R
import com.udarasa.app.data.repository.fake.FakeAsthmaRepository
import com.udarasa.app.domain.model.RiskAssessment
import com.udarasa.app.domain.model.RiskLevel
import com.udarasa.app.ui.components.HistoryItemCard
import com.udarasa.app.ui.components.containerColor
import com.udarasa.app.ui.components.labelRes
import com.udarasa.app.ui.components.onContainerColor
import com.udarasa.app.ui.theme.UdarasaTheme
import com.udarasa.app.util.toLocalDate
import com.udarasa.app.util.toShortDayDateLabel
import com.udarasa.app.util.toTimeLabel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import java.time.ZoneId

@Composable
fun HistoryScreen(
    viewModel: HistoryViewModel,
    onNavigateToResult: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val message = uiState.messageRes?.let { stringResource(it) }
    LaunchedEffect(message) {
        message?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.onMessageShown()
        }
    }
    HistoryContent(
        uiState = uiState,
        onFilterChange = viewModel::onFilterChange,
        onItemClick = onNavigateToResult,
        onRequestDelete = viewModel::requestDelete,
        onConfirmDelete = viewModel::confirmDelete,
        onCancelDelete = viewModel::cancelDelete,
        snackbarHostState = snackbarHostState,
        modifier = modifier,
    )
}

@Composable
fun HistoryContent(
    uiState: HistoryUiState,
    onFilterChange: (RiskLevel?) -> Unit,
    onItemClick: (Long) -> Unit,
    onRequestDelete: (Long) -> Unit,
    onConfirmDelete: () -> Unit,
    onCancelDelete: () -> Unit,
    modifier: Modifier = Modifier,
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() },
) {
    Surface(modifier = modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Box {
            LazyColumn(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .widthIn(max = 640.dp)
                    .fillMaxSize()
                    .statusBarsPadding(),
                contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                item(key = "title") {
                    Text(stringResource(R.string.history_title), style = MaterialTheme.typography.headlineSmall)
                }
                item(key = "filters") {
                    FilterRow(selected = uiState.filter, onFilterChange = onFilterChange)
                }
                if (!uiState.isLoading && uiState.sections.isEmpty()) {
                    item(key = "empty") {
                        Text(
                            text = stringResource(
                                if (uiState.totalCount == 0) R.string.history_empty else R.string.history_empty_filtered,
                            ),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth().padding(vertical = 48.dp).animateItem(),
                        )
                    }
                }
                uiState.sections.forEach { section ->
                    item(key = "header_${section.period.name}") {
                        Text(
                            text = stringResource(section.period.labelRes).uppercase(),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 6.dp).animateItem(),
                        )
                    }
                    items(section.items, key = { it.id }) { assessment ->
                        SwipeToDeleteItem(
                            assessment = assessment,
                            onClick = { onItemClick(assessment.id) },
                            onRequestDelete = { onRequestDelete(assessment.id) },
                            modifier = Modifier.animateItem(),
                        )
                    }
                }
            }
            SnackbarHost(snackbarHostState, modifier = Modifier.align(Alignment.BottomCenter))
        }
    }
    uiState.pendingDelete?.let { assessment ->
        DeleteDialog(assessment = assessment, onConfirm = onConfirmDelete, onDismiss = onCancelDelete)
    }
}

@Composable
private fun FilterRow(selected: RiskLevel?, onFilterChange: (RiskLevel?) -> Unit, modifier: Modifier = Modifier) {
    val options: List<RiskLevel?> = listOf(null) + RiskLevel.entries
    LazyRow(modifier = modifier, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(options, key = { it?.name ?: "ALL" }) { level ->
            val isSelected = selected == level
            FilterChip(
                selected = isSelected,
                onClick = { onFilterChange(level) },
                modifier = Modifier.animateItem(),
                label = {
                    Text(stringResource(level?.labelRes() ?: R.string.history_filter_all))
                },
                leadingIcon = if (isSelected) {
                    { Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(18.dp)) }
                } else {
                    null
                },
                shape = MaterialTheme.shapes.extraLarge,
                border = null,
                colors = FilterChipDefaults.filterChipColors(
                    containerColor = level?.containerColor() ?: MaterialTheme.colorScheme.surfaceContainer,
                    labelColor = level?.onContainerColor() ?: MaterialTheme.colorScheme.onSurface,
                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                    selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                    selectedLeadingIconColor = MaterialTheme.colorScheme.onPrimary,
                ),
            )
        }
    }
}

@Composable
private fun SwipeToDeleteItem(
    assessment: RiskAssessment,
    onClick: () -> Unit,
    onRequestDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val state = rememberSwipeToDismissBoxState()
    val scope = rememberCoroutineScope()
    val deleteLabel = stringResource(R.string.action_delete)
    SwipeToDismissBox(
        state = state,
        modifier = modifier.semantics {
            customActions = listOf(CustomAccessibilityAction(deleteLabel) { onRequestDelete(); true })
        },
        enableDismissFromStartToEnd = false,
        onDismiss = {
            onRequestDelete()
            scope.launch { state.reset() }
        },
        backgroundContent = {
            val active = state.dismissDirection == SwipeToDismissBoxValue.EndToStart
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        if (active) MaterialTheme.colorScheme.errorContainer else Color.Transparent,
                        MaterialTheme.shapes.medium,
                    )
                    .padding(horizontal = 20.dp),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (active) {
                    Icon(
                        Icons.Rounded.DeleteOutline,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onErrorContainer,
                    )
                }
            }
        },
    ) {
        HistoryItemCard(assessment = assessment, onClick = onClick)
    }
}

@Composable
private fun DeleteDialog(assessment: RiskAssessment, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    val label = "${assessment.assessedAt.toShortDayDateLabel()} ${assessment.assessedAt.toTimeLabel()}"
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Rounded.DeleteOutline, contentDescription = null) },
        title = { Text(stringResource(R.string.history_delete_title)) },
        text = { Text(stringResource(R.string.history_delete_body, label)) },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(stringResource(R.string.action_delete), color = MaterialTheme.colorScheme.error)
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) } },
    )
}

private fun previewState(filter: RiskLevel? = null): HistoryUiState = runBlocking {
    val now = System.currentTimeMillis()
    val zone = ZoneId.systemDefault()
    val all = FakeAsthmaRepository.withSampleData(now).observeAssessments().first()
    val filtered = filter?.let { level -> all.filter { it.riskLevel == level } } ?: all
    HistoryUiState(
        isLoading = false,
        filter = filter,
        sections = filtered.toHistorySections(now.toLocalDate(zone), zone),
        totalCount = all.size,
    )
}

@PreviewLightDark
@Composable
private fun HistoryContentPreview() {
    UdarasaTheme {
        HistoryContent(
            uiState = previewState(),
            onFilterChange = {}, onItemClick = {}, onRequestDelete = {}, onConfirmDelete = {}, onCancelDelete = {},
        )
    }
}

@PreviewLightDark
@Composable
private fun HistoryContentFilteredEmptyPreview() {
    UdarasaTheme {
        HistoryContent(
            uiState = previewState(RiskLevel.TINGGI),
            onFilterChange = {}, onItemClick = {}, onRequestDelete = {}, onConfirmDelete = {}, onCancelDelete = {},
        )
    }
}
