package com.udarasa.app.ui.dashboard

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Assignment
import androidx.compose.material.icons.automirrored.rounded.DirectionsWalk
import androidx.compose.material.icons.automirrored.rounded.FactCheck
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Medication
import androidx.compose.material.icons.rounded.MonitorHeart
import androidx.compose.material.icons.rounded.NotificationsNone
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Devices
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.udarasa.app.R
import com.udarasa.app.data.repository.fake.FakeAirQualityRepository
import com.udarasa.app.data.repository.fake.FakeAsthmaRepository
import com.udarasa.app.domain.model.ActivityAdvice
import com.udarasa.app.domain.model.ActivityAdviceStatus
import com.udarasa.app.domain.model.MedicationType
import com.udarasa.app.domain.model.RiskAssessment
import com.udarasa.app.ui.LocalShowCalculationDetails
import com.udarasa.app.ui.components.AirQualityCard
import com.udarasa.app.ui.components.HeroSkyBackground
import com.udarasa.app.ui.components.QuickActionCard
import com.udarasa.app.ui.components.RiskGauge
import com.udarasa.app.ui.components.SimpleStatusCard
import com.udarasa.app.ui.components.activityWindowLabel
import com.udarasa.app.ui.components.previewActivityAdvice
import com.udarasa.app.ui.theme.UdarasaTheme
import com.udarasa.app.util.DAY_MILLIS
import com.udarasa.app.util.toDayDateLabel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import java.time.ZoneId

@Composable
fun DashboardScreen(
    viewModel: DashboardViewModel,
    onNavigateToSymptomCheck: () -> Unit,
    onNavigateToPeakFlow: () -> Unit,
    onNavigateToMedication: () -> Unit,
    onNavigateToAirQuality: () -> Unit,
    onNavigateToSettings: () -> Unit,
    onNavigateToResult: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    DashboardContent(
        uiState = uiState,
        onRefresh = viewModel::refreshAirQuality,
        onAirQualityMessageShown = viewModel::onAirQualityMessageShown,
        onSymptomCheckClick = onNavigateToSymptomCheck,
        onPeakFlowClick = onNavigateToPeakFlow,
        onMedicationClick = onNavigateToMedication,
        onAirQualityClick = onNavigateToAirQuality,
        onNotificationsClick = onNavigateToSettings,
        onAssessmentClick = onNavigateToResult,
        onPefRecheckClick = onNavigateToSettings,
        modifier = modifier,
    )
}

/**
 * Beranda sederhana (docs/SIMPLE_UX.md, Figma S03): sapaan, ajakan cek bila belum cek/lebih dari 24 jam, kartu status
 * tanpa angka (gauge berskor hanya saat Detail perhitungan menyala), polusi ringkas, waktu aman keluar, aksi cepat,
 * dan peringatan obat darurat.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardContent(
    uiState: DashboardUiState,
    onRefresh: () -> Unit,
    onAirQualityMessageShown: () -> Unit,
    onSymptomCheckClick: () -> Unit,
    onPeakFlowClick: () -> Unit,
    onMedicationClick: () -> Unit,
    onAirQualityClick: () -> Unit,
    onNotificationsClick: () -> Unit,
    onAssessmentClick: (Long) -> Unit,
    modifier: Modifier = Modifier,
    onPefRecheckClick: () -> Unit = {},
) {
    val snackbarHostState = remember { SnackbarHostState() }
    val message = uiState.airQualityMessage?.let { stringResource(it) }
    val retryLabel = stringResource(R.string.action_retry)
    LaunchedEffect(message) {
        message?.let {
            val result = snackbarHostState.showSnackbar(it, actionLabel = retryLabel, duration = SnackbarDuration.Long)
            onAirQualityMessageShown()
            if (result == SnackbarResult.ActionPerformed) onRefresh()
        }
    }
    Surface(modifier = modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Box {
            PullToRefreshBox(isRefreshing = uiState.isRefreshing, onRefresh = onRefresh) {
                Box(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
                    HeroSkyBackground(category = uiState.airQualityCategory, height = 330.dp)
                    Column(
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .widthIn(max = 640.dp)
                            .fillMaxWidth()
                            .statusBarsPadding()
                            .padding(horizontal = 20.dp)
                            .padding(top = 4.dp, bottom = 24.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Header(
                            dateLabel = uiState.today.toDayDateLabel(),
                            userName = uiState.userName,
                            onNotificationsClick = onNotificationsClick,
                        )
                        if (uiState.needsCheckIn && !uiState.isLoading) {
                            CheckInCard(onCheckClick = onSymptomCheckClick)
                        }
                        uiState.latestAssessment?.let { assessment ->
                            StatusCard(
                                assessment = assessment,
                                isStale = uiState.isAssessmentStale,
                                onClick = { onAssessmentClick(assessment.id) },
                                onRecordPefClick = onPeakFlowClick,
                            )
                        }
                        AirQualityCard(
                            airQuality = uiState.airQuality,
                            placeName = uiState.placeName,
                            onClick = onAirQualityClick,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        uiState.activityAdvice?.let { advice ->
                            ActivityRow(advice = advice, onClick = onAirQualityClick)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            QuickActionCard(
                                icon = Icons.AutoMirrored.Rounded.Assignment,
                                label = stringResource(R.string.dashboard_action_symptom),
                                onClick = onSymptomCheckClick,
                                modifier = Modifier.weight(1f),
                            )
                            QuickActionCard(
                                icon = Icons.Rounded.MonitorHeart,
                                label = stringResource(R.string.dashboard_action_pef),
                                onClick = onPeakFlowClick,
                                modifier = Modifier.weight(1f),
                            )
                            QuickActionCard(
                                icon = Icons.Rounded.Medication,
                                label = stringResource(R.string.dashboard_action_medication),
                                onClick = onMedicationClick,
                                modifier = Modifier.weight(1f),
                            )
                        }
                        if (uiState.showRelieverWarning) {
                            RelieverWarning(count = uiState.relieverUsesLast7Days, onClick = onMedicationClick)
                        }
                        if (uiState.pefRecheckDue) {
                            PefRecheckCard(onClick = onPefRecheckClick)
                        }
                    }
                }
            }
            SnackbarHost(snackbarHostState, modifier = Modifier.align(Alignment.BottomCenter))
        }
    }
}

@Composable
private fun Header(dateLabel: String, userName: String, onNotificationsClick: () -> Unit, modifier: Modifier = Modifier) {
    Row(modifier = modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = dateLabel,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = if (userName.isBlank()) {
                    stringResource(R.string.dashboard_greeting_anonymous)
                } else {
                    stringResource(R.string.dashboard_greeting, userName)
                },
                style = MaterialTheme.typography.headlineSmall,
            )
        }
        FilledIconButton(
            onClick = onNotificationsClick,
            modifier = Modifier.size(48.dp),
            colors = IconButtonDefaults.filledIconButtonColors(
                containerColor = MaterialTheme.colorScheme.surface,
                contentColor = MaterialTheme.colorScheme.onSurface,
            ),
        ) {
            Icon(Icons.Rounded.NotificationsNone, contentDescription = stringResource(R.string.dashboard_notifications))
        }
    }
}

/**
 * Kartu status Beranda: "Kondisi hari ini" (atau "Hasil cek terakhir · tanggal" bila lebih dari 24 jam) + kata status dan
 * kalimat, ketuk → Hasil Cek. Detail perhitungan menyala → gauge dengan skor di dalam kartu.
 */
@Composable
private fun StatusCard(
    assessment: RiskAssessment,
    isStale: Boolean,
    onClick: () -> Unit,
    onRecordPefClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val overline = if (isStale) {
        stringResource(R.string.status_overline_last, assessment.assessedAt.toDayDateLabel())
    } else {
        stringResource(R.string.status_overline_today)
    }
    val showDetails = LocalShowCalculationDetails.current
    SimpleStatusCard(
        level = assessment.riskLevel,
        overline = overline,
        modifier = modifier,
        onClick = onClick,
        actionLabel = stringResource(R.string.status_see_steps),
    ) {
        if (showDetails) {
            RiskGauge(
                score = assessment.riskScore,
                level = assessment.riskLevel,
                breathing = true,
                onRecordPefClick = onRecordPefClick,
                modifier = Modifier.align(Alignment.CenterHorizontally),
            )
        }
    }
}

/**
 * Baris "Waktu aman keluar 07.00–09.00 ›" (komponen Figma `ActivityRow`, S03) → tab Polusi.
 * Saat kondisi asma perlu perhatian menjadi "Tunda olahraga hari ini"; tidak tampil bila prakiraan belum ada.
 */
@Composable
private fun ActivityRow(advice: ActivityAdvice, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val best = advice.bestWindow
    if (best == null || advice.status == ActivityAdviceStatus.NO_DATA) return
    val postpone = advice.status == ActivityAdviceStatus.POSTPONE_HEALTH
    Surface(
        onClick = onClick,
        modifier = modifier.fillMaxWidth().heightIn(min = 48.dp),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        contentColor = MaterialTheme.colorScheme.onSurface,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                Icons.AutoMirrored.Rounded.DirectionsWalk,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp),
            )
            Spacer(Modifier.size(10.dp))
            if (postpone) {
                Text(
                    text = stringResource(R.string.dashboard_activity_postpone),
                    style = MaterialTheme.typography.labelLarge,
                    modifier = Modifier.weight(1f),
                )
            } else {
                Text(
                    text = stringResource(R.string.dashboard_activity_label),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = activityWindowLabel(best, advice.generatedAt, ZoneId.systemDefault()),
                    style = MaterialTheme.typography.labelLarge,
                )
            }
            Icon(
                Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

/** "Bagaimana napas Anda hari ini?" + tombol utama "Cek kondisi saya" (belum ada cek atau cek > 24 jam). */
@Composable
private fun CheckInCard(onCheckClick: () -> Unit, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(
                modifier = Modifier.size(56.dp).background(MaterialTheme.colorScheme.primaryContainer, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    Icons.AutoMirrored.Rounded.FactCheck,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                )
            }
            Text(stringResource(R.string.dashboard_no_assessment_title), style = MaterialTheme.typography.titleMedium)
            Text(
                text = stringResource(R.string.dashboard_no_assessment_body),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.size(4.dp))
            Button(onClick = onCheckClick, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                Text(stringResource(R.string.dashboard_check_now))
            }
        }
    }
}

@Composable
private fun RelieverWarning(count: Int, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Card(
        onClick = onClick,
        modifier = modifier.fillMaxWidth().heightIn(min = 48.dp),
        shape = MaterialTheme.shapes.small,
        colors = CardDefaults.cardColors(
            containerColor = UdarasaTheme.colors.zoneYellowContainer,
            contentColor = UdarasaTheme.colors.onZoneYellowContainer,
        ),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.Rounded.WarningAmber, contentDescription = null)
            Spacer(Modifier.size(12.dp))
            Text(
                text = stringResource(R.string.dashboard_reliever_warning, count),
                style = MaterialTheme.typography.bodyMedium,
            )
        }
    }
}

/** Kartu kecil "Saatnya cek ulang angka tiupan terbaik ›" (docs/SIMPLE_UX.md §Tiupan napas fleksibel). */
@Composable
private fun PefRecheckCard(onClick: () -> Unit, modifier: Modifier = Modifier) {
    Card(
        onClick = onClick,
        modifier = modifier.fillMaxWidth().heightIn(min = 48.dp),
        shape = MaterialTheme.shapes.small,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        ),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.Rounded.MonitorHeart, contentDescription = null)
            Spacer(Modifier.size(12.dp))
            Text(
                text = stringResource(R.string.dashboard_pef_recheck),
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.weight(1f),
            )
            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null)
        }
    }
}

private fun previewState(withAssessment: Boolean, stale: Boolean = false): DashboardUiState = runBlocking {
    val now = System.currentTimeMillis()
    val asthma = FakeAsthmaRepository.withSampleData(now)
    val weekAgo = now - 7 * DAY_MILLIS
    val latest = asthma.observeLatestAssessment().first()
    DashboardUiState(
        isLoading = false,
        today = now,
        userName = "Raka",
        latestAssessment = when {
            !withAssessment -> null
            stale -> latest?.copy(assessedAt = now - 2 * DAY_MILLIS)
            else -> latest
        },
        airQuality = FakeAirQualityRepository(now).observeLatest().first(),
        placeName = "Sleman",
        relieverUsesLast7Days = asthma.observeMedicationLogs().first()
            .count { it.type == MedicationType.PELEGA && it.takenAt >= weekAgo },
        activityAdvice = previewActivityAdvice(controlScore = if (withAssessment) 2 else null),
    )
}

@Composable
private fun DashboardPreviewContent(uiState: DashboardUiState, showCalculationDetails: Boolean = false) {
    UdarasaTheme {
        CompositionLocalProvider(LocalShowCalculationDetails provides showCalculationDetails) {
            DashboardContent(
                uiState = uiState,
                onRefresh = {}, onAirQualityMessageShown = {}, onSymptomCheckClick = {}, onPeakFlowClick = {},
                onMedicationClick = {}, onAirQualityClick = {}, onNotificationsClick = {}, onAssessmentClick = {},
            )
        }
    }
}

@Preview(name = "Font 1.3", fontScale = 1.3f, showBackground = true)
@Preview(name = "Tablet", device = Devices.TABLET, showBackground = true)
@PreviewLightDark
@Composable
private fun DashboardContentPreview() {
    DashboardPreviewContent(previewState(withAssessment = true))
}

@PreviewLightDark
@Composable
private fun DashboardContentDetailPreview() {
    DashboardPreviewContent(previewState(withAssessment = true), showCalculationDetails = true)
}

@PreviewLightDark
@Composable
private fun DashboardContentStalePreview() {
    DashboardPreviewContent(previewState(withAssessment = true, stale = true))
}

@PreviewLightDark
@Composable
private fun DashboardContentStaleDetailPreview() {
    DashboardPreviewContent(previewState(withAssessment = true, stale = true), showCalculationDetails = true)
}

@PreviewLightDark
@Composable
private fun DashboardContentEmptyPreview() {
    DashboardPreviewContent(previewState(withAssessment = false).copy(relieverUsesLast7Days = 0, pefRecheckDue = true))
}
