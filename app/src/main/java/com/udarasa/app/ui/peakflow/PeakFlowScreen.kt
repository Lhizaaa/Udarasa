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
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.ui.graphics.StrokeCap
import com.udarasa.app.domain.pef.PefBaseline
import com.udarasa.app.ui.components.PefInfoLink
import com.udarasa.app.ui.components.PefInfoSheet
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
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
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

/** Layar tiupan napas: hubungkan ViewModel ke tampilan. */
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
    val bestUpdatedMessage = uiState.bestUpdatedLpm?.let { stringResource(R.string.peak_flow_best_updated, it) }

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
    LaunchedEffect(bestUpdatedMessage) {
        bestUpdatedMessage?.let {
            viewModel.onBestUpdatedShown()
            snackbarHostState.showSnackbar(it, duration = SnackbarDuration.Long)
        }
    }

    PeakFlowContent(
        uiState = uiState,
        onSave = viewModel::save,
        onAcceptNewBest = viewModel::acceptNewBest,
        onDismissNewBest = viewModel::dismissNewBest,
        onBack = onNavigateBack,
        onOpenProfile = onNavigateToSettings,
        snackbarHostState = snackbarHostState,
        modifier = modifier,
    )
}

/** Tampilan tiupan napas (tanpa logika). */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PeakFlowContent(
    uiState: PeakFlowUiState,
    onSave: (Int) -> Unit,
    onBack: () -> Unit,
    onOpenProfile: () -> Unit,
    modifier: Modifier = Modifier,
    onAcceptNewBest: () -> Unit = {},
    onDismissNewBest: () -> Unit = {},
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() },
    initialValue: String = "",
) {
    val haptic = LocalHapticFeedback.current
    var valueText by rememberSaveable { mutableStateOf(initialValue) }
    var showPefInfo by rememberSaveable { mutableStateOf(false) }
    val personalBest = uiState.personalBestPef
    val baseline = uiState.baseline
    val canMeasure = personalBest != null || baseline != null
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
                    enabled = !uiState.isSaving && canMeasure && valueText.isNotEmpty(),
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
            if (!uiState.isLoading && !canMeasure) {
                NoPersonalBestCard(onOpenProfile = onOpenProfile, modifier = Modifier.widthIn(max = 640.dp))
            }
            InputCard(
                valueText = valueText,
                onValueChange = { valueText = it.filter(Char::isDigit).take(MAX_PEF_DIGITS) },
                percent = percent,
                zone = zone,
                personalBest = personalBest,
                baseline = baseline,
                isMorningNow = uiState.isMorningNow,
                enabled = canMeasure,
                onDone = { valueText.toIntOrNull()?.let(onSave) },
                modifier = Modifier.widthIn(max = 640.dp),
            )
            Box(modifier = Modifier.widthIn(max = 640.dp).fillMaxWidth()) {
                PefInfoLink(onClick = { showPefInfo = true })
            }
            if (baseline != null) {
                BaselineProgressCard(progress = baseline, isMorningNow = uiState.isMorningNow, modifier = Modifier.widthIn(max = 640.dp))
                RecordedDaysChartCard(days = baseline.recordedDays, modifier = Modifier.widthIn(max = 640.dp))
            } else {
                ZoneScaleCard(percent = percent, modifier = Modifier.widthIn(max = 640.dp))
                HistoryChartCard(days = uiState.lastSevenDays, modifier = Modifier.widthIn(max = 640.dp))
            }
        }
    }

    if (showPefInfo) {
        PefInfoSheet(onDismiss = { showPefInfo = false })
    }
    uiState.newBestOffer?.let { offer ->
        NewBestSheet(offer = offer, onAccept = onAcceptNewBest, onDismiss = onDismissNewBest)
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
    baseline: BaselineProgress?,
    isMorningNow: Boolean,
    enabled: Boolean,
    onDone: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val inputLabel = stringResource(
        if (isMorningNow) R.string.peak_flow_input_label_morning else R.string.peak_flow_input_label_evening,
    )
    SectionCard(modifier = modifier) {
        Text(
            text = inputLabel,
            style = MaterialTheme.typography.labelLarge,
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
            if (baseline != null) {
                val slotRecorded = if (isMorningNow) baseline.morningDone else baseline.eveningDone
                Text(
                    text = stringResource(
                        when {
                            !slotRecorded -> R.string.peak_flow_baseline_placeholder
                            isMorningNow -> R.string.peak_flow_recorded_morning
                            else -> R.string.peak_flow_recorded_evening
                        },
                    ),
                    style = if (slotRecorded) MaterialTheme.typography.titleSmall else MaterialTheme.typography.bodyMedium,
                    color = if (slotRecorded) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                )
                return@Row
            }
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
                style = if (percent != null) MaterialTheme.typography.labelLarge else MaterialTheme.typography.bodyMedium,
                color = if (percent != null) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f, fill = false),
            )
            AnimatedVisibility(visible = zone != null) {
                zone?.let { ActionZoneBadge(zone = it) }
            }
        }
    }
}

/** Kartu "Mencari angka terbaik Anda": progres hari, catatan pagi/sore, angka terbaik sementara. */
@Composable
private fun BaselineProgressCard(progress: BaselineProgress, isMorningNow: Boolean, modifier: Modifier = Modifier) {
    val target = PefBaseline.TARGET_DAYS
    val morning = stringResource(
        if (progress.morningDone) R.string.peak_flow_baseline_morning_done else R.string.peak_flow_baseline_morning_missed,
    )
    val evening = stringResource(
        if (progress.eveningDone) R.string.peak_flow_baseline_evening_done else R.string.peak_flow_baseline_evening_later,
    )
    val slotsDescription = stringResource(
        R.string.peak_flow_baseline_slots_description,
        stringResource(if (progress.morningDone) R.string.peak_flow_baseline_slot_done else R.string.peak_flow_baseline_slot_pending),
        stringResource(if (progress.eveningDone) R.string.peak_flow_baseline_slot_done else R.string.peak_flow_baseline_slot_pending),
    )
    SectionCard(modifier = modifier) {
        Text(stringResource(R.string.peak_flow_baseline_title), style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(8.dp))
        Text(
            text = stringResource(R.string.peak_flow_baseline_body),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(14.dp))
        LinearProgressIndicator(
            progress = { progress.day.toFloat() / target },
            modifier = Modifier.fillMaxWidth().height(8.dp),
            strokeCap = StrokeCap.Round,
            gapSize = 0.dp,
            drawStopIndicator = {},
        )
        Spacer(Modifier.height(8.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(
                text = stringResource(R.string.peak_flow_baseline_day, progress.day, target),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = stringResource(R.string.peak_flow_baseline_slots, morning, evening),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.clearAndSetSemantics { contentDescription = slotsDescription },
            )
        }
        Spacer(Modifier.height(12.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.primaryContainer, MaterialTheme.shapes.small)
                .padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(R.string.peak_flow_baseline_best_label),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
            )
            Text(
                text = progress.bestSoFar?.let { stringResource(R.string.peak_flow_baseline_best_value, it) }
                    ?: stringResource(R.string.peak_flow_baseline_best_none),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
            )
        }
    }
}

/** Grafik "Catatan {n} hari" selama mencari angka terbaik: warna netral, tanpa zona dan tanpa angka sumbu. */
@Composable
private fun RecordedDaysChartCard(days: List<DailyPeakFlow>, modifier: Modifier = Modifier) {
    val maxValue = days.maxOfOrNull { it.bestValueLpm ?: 0 }?.takeIf { it > 0 }
    SectionCard(modifier = modifier) {
        Text(stringResource(R.string.peak_flow_records_title, days.size), style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(14.dp))
        if (days.isEmpty() || maxValue == null) {
            Text(
                text = stringResource(R.string.peak_flow_records_empty),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        } else {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround) {
                days.forEach { day -> NeutralDayBar(day = day, maxValue = maxValue, maxBarHeight = 80.dp) }
            }
        }
    }
}

@Composable
private fun NeutralDayBar(day: DailyPeakFlow, maxValue: Int, maxBarHeight: Dp, modifier: Modifier = Modifier) {
    val value = day.bestValueLpm ?: 0
    val description = stringResource(R.string.peak_flow_bar_description_value, day.date.toDayLabel(), value)
    val fraction by animateFloatAsState(
        targetValue = (value.toFloat() / maxValue).coerceIn(0.08f, 1f),
        animationSpec = tween(durationMillis = 600),
        label = "neutralDayBar",
    )
    Column(
        modifier = modifier.clearAndSetSemantics { contentDescription = description },
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(modifier = Modifier.height(maxBarHeight), contentAlignment = Alignment.BottomCenter) {
            Box(
                modifier = Modifier
                    .width(22.dp)
                    .height(maxBarHeight * fraction)
                    .background(MaterialTheme.colorScheme.primary, MaterialTheme.shapes.small),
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

/** Lembar "Tiupan tertinggi Anda sejauh ini". */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun NewBestSheet(offer: NewBestOffer, onAccept: () -> Unit, onDismiss: () -> Unit) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        NewBestSheetContent(offer = offer, onAccept = onAccept, onDismiss = onDismiss)
    }
}

@Composable
private fun NewBestSheetContent(offer: NewBestOffer, onAccept: () -> Unit, onDismiss: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(start = 24.dp, end = 24.dp, bottom = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Text(stringResource(R.string.peak_flow_new_best_title), style = MaterialTheme.typography.titleLarge)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(UdarasaTheme.colors.zoneGreenContainer, MaterialTheme.shapes.small)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(R.string.peak_flow_new_best_value, offer.valueLpm),
                style = MaterialTheme.typography.titleLarge,
                color = UdarasaTheme.colors.onZoneGreenContainer,
            )
            Spacer(Modifier.width(10.dp))
            Text(
                text = stringResource(R.string.peak_flow_new_best_previous, offer.previousLpm),
                style = MaterialTheme.typography.bodyMedium,
                color = UdarasaTheme.colors.onZoneGreenContainer,
            )
        }
        Text(
            text = stringResource(R.string.peak_flow_new_best_body, offer.valueLpm),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Button(onClick = onAccept, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)) {
            Text(stringResource(R.string.peak_flow_new_best_accept))
        }
        TextButton(onClick = onDismiss, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
            Text(stringResource(R.string.peak_flow_new_best_dismiss))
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

private fun searchingPreviewState(): PeakFlowUiState = runBlocking {
    val now = System.currentTimeMillis()
    val zone = ZoneId.systemDefault()
    val readings = FakeAsthmaRepository.withSampleData(now).observePeakFlows().first()
    PeakFlowUiState(
        isLoading = false,
        baseline = BaselineProgress(
            day = 5,
            bestSoFar = readings.maxOfOrNull { it.valueLpm },
            morningDone = true,
            eveningDone = false,
            recordedDays = readings.toRecordedDays(zone),
        ),
        isMorningNow = true,
    )
}

@PreviewLightDark
@Composable
private fun PeakFlowContentSearchingPreview() {
    UdarasaTheme {
        PeakFlowContent(
            uiState = searchingPreviewState(),
            onSave = {},
            onBack = {},
            onOpenProfile = {},
        )
    }
}

@PreviewLightDark
@Composable
private fun NewBestSheetPreview() {
    UdarasaTheme {
        Surface {
            NewBestSheetContent(offer = NewBestOffer(valueLpm = 520, previousLpm = 500), onAccept = {}, onDismiss = {})
        }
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
