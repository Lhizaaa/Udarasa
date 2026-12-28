package com.udarasa.app.ui.medication

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Medication
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.udarasa.app.R
import com.udarasa.app.data.repository.fake.FakeAsthmaRepository
import com.udarasa.app.domain.model.MedicationLog
import com.udarasa.app.domain.model.MedicationType
import com.udarasa.app.ui.components.UdarasaTextField
import com.udarasa.app.ui.theme.UdarasaTheme
import com.udarasa.app.util.DAY_MILLIS
import com.udarasa.app.util.toLocalDate
import com.udarasa.app.util.toShortDayDateLabel
import com.udarasa.app.util.toTimeLabel
import java.time.LocalDate
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking

@StringRes
fun MedicationType.labelRes(): Int = when (this) {
    MedicationType.PENGONTROL -> R.string.medication_controller
    MedicationType.PELEGA -> R.string.medication_reliever
}

/** Layar catat obat: hubungkan ViewModel ke tampilan. */
@Composable
fun MedicationScreen(
    viewModel: MedicationViewModel,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val savedMessage = stringResource(R.string.medication_saved)
    val errorMessage = uiState.errorRes?.let { stringResource(it) }
    LaunchedEffect(uiState.savedEventId) {
        if (uiState.savedEventId == null) return@LaunchedEffect
        snackbarHostState.showSnackbar(savedMessage)
        viewModel.onSavedEventConsumed()
    }
    LaunchedEffect(errorMessage) {
        errorMessage?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.onErrorShown()
        }
    }
    MedicationContent(
        uiState = uiState,
        onLog = viewModel::log,
        onBack = onNavigateBack,
        snackbarHostState = snackbarHostState,
        modifier = modifier,
    )
}

/** Tampilan catat obat (tanpa logika). */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MedicationContent(
    uiState: MedicationUiState,
    onLog: (MedicationType, Int, String) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() },
    today: LocalDate = System.currentTimeMillis().toLocalDate(),
) {
    val haptic = LocalHapticFeedback.current
    var type by rememberSaveable { mutableStateOf(MedicationType.PELEGA) }
    var puffs by rememberSaveable { mutableIntStateOf(1) }
    var note by rememberSaveable { mutableStateOf("") }
    LaunchedEffect(uiState.savedEventId) {
        if (uiState.savedEventId != null) note = ""
    }
    val groups = remember(uiState.recentLogs) { uiState.recentLogs.groupBy { it.takenAt.toLocalDate() } }

    Scaffold(
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.medication_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.action_back))
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
            )
        },
        bottomBar = {
            Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                Button(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        onLog(type, puffs, note)
                    },
                    enabled = !uiState.isSaving,
                    modifier = Modifier
                        .widthIn(max = 640.dp)
                        .navigationBarsPadding()
                        .padding(horizontal = 20.dp, vertical = 16.dp)
                        .fillMaxWidth()
                        .heightIn(min = 52.dp),
                ) {
                    if (uiState.isSaving) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                    } else {
                        Text(stringResource(R.string.medication_submit))
                    }
                }
            }
        },
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            item(key = "type") {
                TypeSelector(selected = type, onSelect = { type = it }, modifier = Modifier.widthIn(max = 640.dp))
            }
            item(key = "form") {
                FormCard(
                    puffs = puffs,
                    onPuffsChange = { puffs = it.coerceIn(MedicationViewModel.PUFFS_RANGE) },
                    note = note,
                    onNoteChange = { note = it.take(MedicationViewModel.MAX_NOTE_LENGTH) },
                    modifier = Modifier.widthIn(max = 640.dp),
                )
            }
            if (uiState.showRelieverWarning) {
                item(key = "warning") {
                    RelieverWarning(
                        count = uiState.relieverUsesLast7Days,
                        modifier = Modifier.widthIn(max = 640.dp).animateItem(),
                    )
                }
            }
            if (!uiState.isLoading && uiState.recentLogs.isEmpty()) {
                item(key = "empty") {
                    Text(
                        text = stringResource(R.string.medication_empty),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp),
                    )
                }
            }
            groups.forEach { (date, logs) ->
                item(key = "day_${date.toEpochDay()}") {
                    Text(
                        text = if (date == today) {
                            stringResource(R.string.medication_today)
                        } else {
                            logs.first().takenAt.toShortDayDateLabel()
                        }.uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.widthIn(max = 640.dp).fillMaxWidth().padding(top = 4.dp).animateItem(),
                    )
                }
                items(logs, key = { it.id }) { log ->
                    LogRow(log = log, modifier = Modifier.widthIn(max = 640.dp).animateItem())
                }
            }
        }
    }
}

@Composable
private fun TypeSelector(selected: MedicationType, onSelect: (MedicationType) -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surfaceContainer, CircleShape)
            .padding(4.dp)
            .selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        MedicationType.entries.forEach { option ->
            val isSelected = option == selected
            Surface(
                selected = isSelected,
                onClick = { onSelect(option) },
                shape = CircleShape,
                color = if (isSelected) MaterialTheme.colorScheme.surface else MaterialTheme.colorScheme.surfaceContainer,
                contentColor = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                shadowElevation = if (isSelected) 2.dp else 0.dp,
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .semantics { role = Role.RadioButton },
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = stringResource(option.labelRes()),
                        style = MaterialTheme.typography.titleSmall,
                    )
                }
            }
        }
    }
}

@Composable
private fun FormCard(
    puffs: Int,
    onPuffsChange: (Int) -> Unit,
    note: String,
    onNoteChange: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
    ) {
        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = stringResource(R.string.medication_puffs),
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.weight(1f),
                )
                FilledTonalIconButton(
                    onClick = { onPuffsChange(puffs - 1) },
                    enabled = puffs > MedicationViewModel.PUFFS_RANGE.first,
                    modifier = Modifier.size(48.dp),
                    colors = IconButtonDefaults.filledTonalIconButtonColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainer,
                        contentColor = MaterialTheme.colorScheme.onSurface,
                    ),
                ) {
                    Icon(Icons.Rounded.Remove, contentDescription = stringResource(R.string.medication_puffs_decrease))
                }
                Text(
                    text = puffs.toString(),
                    style = MaterialTheme.typography.headlineSmall,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.width(44.dp).semantics { liveRegion = LiveRegionMode.Polite },
                )
                FilledIconButton(
                    onClick = { onPuffsChange(puffs + 1) },
                    enabled = puffs < MedicationViewModel.PUFFS_RANGE.last,
                    modifier = Modifier.size(48.dp),
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = stringResource(R.string.medication_puffs_increase))
                }
            }
            UdarasaTextField(
                value = note,
                onValueChange = onNoteChange,
                label = stringResource(R.string.medication_note_label),
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun RelieverWarning(count: Int, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.small,
        colors = CardDefaults.cardColors(
            containerColor = UdarasaTheme.colors.zoneYellowContainer,
            contentColor = UdarasaTheme.colors.onZoneYellowContainer,
        ),
    ) {
        Row(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.WarningAmber, contentDescription = null)
            Spacer(Modifier.width(12.dp))
            Text(
                text = stringResource(R.string.medication_reliever_warning, count),
                style = MaterialTheme.typography.bodyMedium,
            )
        }
    }
}

@Composable
private fun LogRow(log: MedicationLog, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
    ) {
        Row(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier.size(40.dp).background(MaterialTheme.colorScheme.primaryContainer, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = if (log.type == MedicationType.PELEGA) Icons.Rounded.Medication else Icons.Rounded.Check,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(20.dp),
                )
            }
            Spacer(Modifier.width(12.dp))
            Column {
                Text(
                    text = stringResource(R.string.medication_log_title, stringResource(log.type.labelRes()), log.puffs),
                    style = MaterialTheme.typography.titleSmall,
                )
                Text(
                    text = listOfNotNull(log.takenAt.toTimeLabel(), log.note).joinToString(" · "),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

private fun previewState(): MedicationUiState = runBlocking {
    val now = System.currentTimeMillis()
    val logs = FakeAsthmaRepository.withSampleData(now).observeMedicationLogs().first()
        .filter { it.takenAt >= now - 7 * DAY_MILLIS }
    MedicationUiState(
        isLoading = false,
        recentLogs = logs,
        relieverUsesLast7Days = logs.count { it.type == MedicationType.PELEGA },
    )
}

@PreviewLightDark
@Composable
private fun MedicationContentPreview() {
    UdarasaTheme {
        MedicationContent(uiState = previewState(), onLog = { _, _, _ -> }, onBack = {})
    }
}
