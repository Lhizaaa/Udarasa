package com.udarasa.app.ui.peakflow

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.unit.sp
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.HelpOutline
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.udarasa.app.R
import com.udarasa.app.data.repository.fake.FakeAsthmaRepository
import com.udarasa.app.domain.model.ActionZone
import com.udarasa.app.ui.LocalShowCalculationDetails
import com.udarasa.app.ui.components.ActionZoneBadge
import com.udarasa.app.ui.simple.simpleLabelRes
import com.udarasa.app.ui.theme.UdarasaTheme
import com.udarasa.app.util.toDayInitial
import com.udarasa.app.util.toDayLabel
import com.udarasa.app.util.toLocalDate
import java.time.ZoneId
import java.util.Locale
import kotlin.math.roundToInt
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking

private const val SCALE_MAX_PERCENT = 120f
private const val MAX_PEF_DIGITS = 3
private val IndonesianLocale: Locale = Locale.forLanguageTag("id-ID")

@Composable
fun PeakFlowScreen(
    viewModel: PeakFlowViewModel,
    onNavigateBack: () -> Unit,
    onNavigateToSymptomCheck: () -> Unit,
    onNavigateToSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val savedMessage = stringResource(R.string.peak_flow_saved)
    val savedAction = stringResource(R.string.peak_flow_saved_action)
    val errorMessage = uiState.errorRes?.let { stringResource(it) }

    LaunchedEffect(uiState.savedEventId) {
        if (uiState.savedEventId == null) return@LaunchedEffect
        val result = snackbarHostState.showSnackbar(savedMessage, savedAction, duration = SnackbarDuration.Long)
        viewModel.onSavedEventConsumed()
        if (result == SnackbarResult.ActionPerformed) onNavigateToSymptomCheck()
    }
    LaunchedEffect(errorMessage) {
        errorMessage?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.onErrorShown()
        }
    }

    PeakFlowContent(
        uiState = uiState,
        onSave = viewModel::save,
        onBack = onNavigateBack,
        onOpenProfile = onNavigateToSettings,
        snackbarHostState = snackbarHostState,
        modifier = modifier,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PeakFlowContent(
    uiState: PeakFlowUiState,
    onSave: (Int) -> Unit,
    onBack: () -> Unit,
    onOpenProfile: () -> Unit,
    modifier: Modifier = Modifier,
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() },
    initialValue: String = "",
) {
    val haptic = LocalHapticFeedback.current
    var valueText by rememberSaveable { mutableStateOf(initialValue) }
    val personalBest = uiState.personalBestPef
    val percent by remember(personalBest) {
        derivedStateOf {
            val value = valueText.toIntOrNull()
            if (value == null || personalBest == null) null else value * 100.0 / personalBest
        }
    }
    val zone by remember(personalBest) { derivedStateOf { ActionZone.fromPefPercent(percent) } }

    LaunchedEffect(uiState.savedEventId) {
        if (uiState.savedEventId != null) valueText = ""
    }

    Scaffold(
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.peak_flow_title)) },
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
                        valueText.toIntOrNull()?.let { value ->
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            onSave(value)
                        }
                    },
                    enabled = !uiState.isSaving && personalBest != null && valueText.isNotEmpty(),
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
                        Text(stringResource(R.string.action_save))
                    }
                }
            }
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            if (!uiState.isLoading && personalBest == null) {
                NoPersonalBestCard(onOpenProfile = onOpenProfile, modifier = Modifier.widthIn(max = 640.dp))
            }
            InputCard(
                valueText = valueText,
                onValueChange = { valueText = it.filter(Char::isDigit).take(MAX_PEF_DIGITS) },
                percent = percent,
                zone = zone,
                personalBest = personalBest,
                onDone = { valueText.toIntOrNull()?.let(onSave) },
                modifier = Modifier.widthIn(max = 640.dp),
            )
            HowToMeasureRow(modifier = Modifier.widthIn(max = 640.dp))
            ZoneScaleCard(percent = percent, modifier = Modifier.widthIn(max = 640.dp))
            HistoryChartCard(days = uiState.lastSevenDays, modifier = Modifier.widthIn(max = 640.dp))
        }
    }
}

@Composable
private fun SectionCard(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(18.dp)) { content() }
    }
}

@Composable
private fun InputCard(
    valueText: String,
    onValueChange: (String) -> Unit,
    percent: Double?,
    zone: ActionZone?,
    personalBest: Int?,
    onDone: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val inputLabel = stringResource(R.string.peak_flow_input_label)
    SectionCard(modifier = modifier) {
        Text(
            text = inputLabel,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
        val focusRequester = remember { FocusRequester() }
        val fieldState = rememberTextFieldState(valueText)
        LaunchedEffect(fieldState) {
            snapshotFlow { fieldState.text.toString() }.collect { text -> if (text != valueText) onValueChange(text) }
        }
        LaunchedEffect(valueText) {
            if (fieldState.text.toString() != valueText) fieldState.setTextAndPlaceCursorAtEnd(valueText)
        }
        val enabled = personalBest != null
        val valueStyle = MaterialTheme.typography.displayLarge.copy(
            fontSize = 56.sp,
            lineHeight = 64.sp,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp)
                .clickable(
                    enabled = enabled,
                    interactionSource = null,
                    indication = null,
                    onClick = { focusRequester.requestFocus() },
                ),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row {
                BasicTextField(
                    state = fieldState,
                    enabled = enabled,
                    lineLimits = TextFieldLineLimits.SingleLine,
                    textStyle = valueStyle,
                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
                    onKeyboardAction = { onDone() },
                    decorator = { innerTextField ->
                        Box(contentAlignment = Alignment.Center) {
                            if (fieldState.text.isEmpty()) {
                                Text(
                                    text = stringResource(R.string.peak_flow_input_placeholder),
                                    style = valueStyle.copy(color = MaterialTheme.colorScheme.outline),
                                )
                            }
                            innerTextField()
                        }
                    },
                    modifier = Modifier
                        .alignByBaseline()
                        .width(IntrinsicSize.Min)
                        .widthIn(min = 48.dp)
                        .focusRequester(focusRequester)
                        .semantics { contentDescription = inputLabel },
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.peak_flow_unit),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.alignByBaseline(),
                )
            }
            Box(
                modifier = Modifier
                    .padding(top = 6.dp)
                    .width(200.dp)
                    .height(2.dp)
                    .background(MaterialTheme.colorScheme.primary, CircleShape),
            )
        }
        Spacer(Modifier.height(14.dp))
        Row(
            modifier = Modifier.fillMaxWidth().heightIn(min = 32.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = if (percent != null && personalBest != null) {
                    stringResource(
                        R.string.peak_flow_percent_of_best,
                        stringResource(zone.simpleLabelRes()).lowercase(IndonesianLocale),
                        percent.roundToInt().toString(),
                    )
                } else {
                    stringResource(R.string.peak_flow_percent_placeholder)
                },
                style = MaterialTheme.typography.bodyMedium,
                color = if (percent != null) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
            )
            AnimatedVisibility(visible = zone != null) {
                zone?.let { ActionZoneBadge(zone = it) }
            }
        }
    }
}

/**
 * Baris "?" yang bisa diketuk (Figma S06): membuka satu kalimat cara mengukur tiupan napas.
 * Tahap 13E menggantinya dengan lembar "Apa itu tiupan napas?".
 */
@Composable
private fun HowToMeasureRow(modifier: Modifier = Modifier) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    val state = stringResource(if (expanded) R.string.peak_flow_help_expanded else R.string.peak_flow_help_collapsed)
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .heightIn(min = 48.dp)
                .clickable(role = Role.Button) { expanded = !expanded }
                .semantics { stateDescription = state }
                .padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                Icons.AutoMirrored.Outlined.HelpOutline,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp),
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = stringResource(R.string.peak_flow_help_title),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
            )
        }
        AnimatedVisibility(visible = expanded) {
            Text(
                text = stringResource(R.string.peak_flow_help_body),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 32.dp, end = 4.dp, bottom = 4.dp),
            )
        }
    }
}

@Composable
private fun ZoneScaleCard(percent: Double?, modifier: Modifier = Modifier) {
    val showDetails = LocalShowCalculationDetails.current
    val knob by animateFloatAsState(
        targetValue = ((percent ?: 0.0).toFloat() / SCALE_MAX_PERCENT).coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 400),
        label = "zoneKnob",
    )
    SectionCard(modifier = modifier) {
        Text(stringResource(R.string.peak_flow_zone_scale_title), style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(14.dp))
        BoxWithConstraints(modifier = Modifier.fillMaxWidth().height(24.dp)) {
            val knobSize = 20.dp
            Row(
                modifier = Modifier.fillMaxWidth().height(10.dp).align(Alignment.Center),
                horizontalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                ScaleSegment(UdarasaTheme.colors.zoneRed, weight = 50f)
                ScaleSegment(UdarasaTheme.colors.zoneYellow, weight = 30f)
                ScaleSegment(UdarasaTheme.colors.zoneGreen, weight = 40f)
            }
            if (percent != null) {
                Box(
                    modifier = Modifier
                        .offset(x = (maxWidth - knobSize) * knob)
                        .size(knobSize)
                        .align(Alignment.CenterStart)
                        .background(MaterialTheme.colorScheme.surface, CircleShape)
                        .border(4.dp, MaterialTheme.colorScheme.onSurface, CircleShape),
                )
            }
        }
        Spacer(Modifier.height(10.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            if (showDetails) {
                ScaleLabel(stringResource(R.string.peak_flow_zone_scale_red))
                ScaleLabel(stringResource(R.string.peak_flow_zone_scale_yellow))
                ScaleLabel(stringResource(R.string.peak_flow_zone_scale_green))
            } else {
                ScaleLabel(stringResource(ActionZone.MERAH.simpleLabelRes()))
                ScaleLabel(stringResource(ActionZone.KUNING.simpleLabelRes()))
                ScaleLabel(stringResource(ActionZone.HIJAU.simpleLabelRes()))
            }
        }
    }
}

@Composable
private fun RowScope.ScaleSegment(color: Color, weight: Float) {
    Box(modifier = Modifier.weight(weight).height(10.dp).background(color, CircleShape))
}

@Composable
private fun ScaleLabel(text: String) {
    Text(text = text, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

@Composable
private fun HistoryChartCard(days: List<DailyPeakFlow>, modifier: Modifier = Modifier) {
    SectionCard(modifier = modifier) {
        Text(stringResource(R.string.peak_flow_history_title), style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(14.dp))
        if (days.none { it.percentOfBest != null }) {
            Text(
                text = stringResource(R.string.peak_flow_history_empty),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(10.dp))
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            days.forEach { day -> DayBar(day = day, maxBarHeight = 80.dp) }
        }
    }
}

@Composable
private fun DayBar(day: DailyPeakFlow, maxBarHeight: Dp, modifier: Modifier = Modifier) {
    val percent = day.percentOfBest
    val description = if (percent != null) {
        stringResource(R.string.peak_flow_bar_description, day.date.toDayLabel(), percent.roundToInt().toString())
    } else {
        stringResource(R.string.peak_flow_bar_description_empty, day.date.toDayLabel())
    }
    val fraction by animateFloatAsState(
        targetValue = ((percent ?: 0.0).toFloat() / SCALE_MAX_PERCENT).coerceIn(0.08f, 1f),
        animationSpec = tween(durationMillis = 600),
        label = "dayBar",
    )
    val color = when (ActionZone.fromPefPercent(percent)) {
        ActionZone.HIJAU -> UdarasaTheme.colors.zoneGreen
        ActionZone.KUNING -> UdarasaTheme.colors.zoneYellow
        ActionZone.MERAH -> UdarasaTheme.colors.zoneRed
        null -> MaterialTheme.colorScheme.surfaceContainer
    }
    Column(
        modifier = modifier.clearAndSetSemantics { contentDescription = description },
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(modifier = Modifier.height(maxBarHeight), contentAlignment = Alignment.BottomCenter) {
            Box(
                modifier = Modifier
                    .width(22.dp)
                    .height(maxBarHeight * (if (percent == null) 0.08f else fraction))
                    .background(color, MaterialTheme.shapes.small),
            )
        }
        Spacer(Modifier.height(4.dp))
        Text(
            text = day.date.toDayInitial(),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun NoPersonalBestCard(onOpenProfile: () -> Unit, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.small,
        colors = CardDefaults.cardColors(
            containerColor = UdarasaTheme.colors.zoneYellowContainer,
            contentColor = UdarasaTheme.colors.onZoneYellowContainer,
        ),
    ) {
        Row(modifier = Modifier.padding(start = 16.dp, end = 8.dp, top = 12.dp, bottom = 4.dp)) {
            Icon(Icons.Outlined.Info, contentDescription = null)
            Spacer(Modifier.width(12.dp))
            Column {
                Text(stringResource(R.string.peak_flow_no_best_title), style = MaterialTheme.typography.titleSmall)
                Text(stringResource(R.string.peak_flow_no_best_body), style = MaterialTheme.typography.bodyMedium)
                TextButton(onClick = onOpenProfile) { Text(stringResource(R.string.peak_flow_open_profile)) }
            }
        }
    }
}

private fun previewState(): PeakFlowUiState = runBlocking {
    val now = System.currentTimeMillis()
    val zone = ZoneId.systemDefault()
    val readings = FakeAsthmaRepository.withSampleData(now).observePeakFlows().first()
    PeakFlowUiState(
        isLoading = false,
        personalBestPef = 500,
        lastSevenDays = readings.toLastSevenDays(now.toLocalDate(zone), zone),
    )
}

@PreviewLightDark
@Composable
private fun PeakFlowContentPreview() {
    UdarasaTheme {
        PeakFlowContent(
            uiState = previewState(),
            onSave = {},
            onBack = {},
            onOpenProfile = {},
            initialValue = "375",
        )
    }
}

@PreviewLightDark
@Composable
private fun PeakFlowContentNoBestPreview() {
    UdarasaTheme {
        PeakFlowContent(
            uiState = PeakFlowUiState(isLoading = false),
            onSave = {},
            onBack = {},
            onOpenProfile = {},
        )
    }
}
