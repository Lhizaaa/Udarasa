package com.udarasa.app.ui.result

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.udarasa.app.R
import com.udarasa.app.data.repository.fake.FakeAsthmaRepository
import com.udarasa.app.domain.fuzzy.FiredRule
import com.udarasa.app.domain.model.RiskAssessment
import com.udarasa.app.domain.model.RiskLevel
import com.udarasa.app.ui.components.ActionZoneBadge
import com.udarasa.app.ui.components.AiConsentDialog
import com.udarasa.app.ui.components.AiExplanationCard
import com.udarasa.app.ui.components.AiExplanationState
import com.udarasa.app.ui.components.MethodChip
import com.udarasa.app.ui.components.RiskGauge
import com.udarasa.app.ui.components.color
import com.udarasa.app.ui.components.toPm25Label
import com.udarasa.app.ui.theme.UdarasaTheme
import com.udarasa.app.util.toDecimalLabel
import kotlin.math.roundToInt
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking

private const val SECTION_DELAY_MILLIS = 80
private const val SECTION_DURATION_MILLIS = 300

@Composable
fun RiskResultScreen(
    viewModel: RiskResultViewModel,
    onNavigateBack: () -> Unit,
    onAskMore: (assessmentId: Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    RiskResultContent(
        uiState = uiState,
        onBack = onNavigateBack,
        modifier = modifier,
        onExplain = viewModel::explain,
        onGiveAiConsent = viewModel::giveAiConsentAndExplain,
        onAskMore = { uiState.assessment?.let { onAskMore(it.id) } },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RiskResultContent(
    uiState: RiskResultUiState,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    onExplain: () -> Unit = {},
    onGiveAiConsent: () -> Unit = {},
    onAskMore: () -> Unit = {},
) {
    var showConsentDialog by rememberSaveable { mutableStateOf(false) }
    Scaffold(
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.result_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.action_back))
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
            )
        },
    ) { padding ->
        val assessment = uiState.assessment
        when {
            uiState.isLoading -> Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
            assessment == null -> Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                Text(stringResource(R.string.result_not_found), style = MaterialTheme.typography.bodyLarge)
            }
            else -> ResultBody(
                uiState = uiState,
                assessment = assessment,
                onExplain = { if (uiState.needsAiConsent) showConsentDialog = true else onExplain() },
                onAskMore = onAskMore,
                modifier = Modifier.padding(padding),
            )
        }
    }
    if (showConsentDialog) {
        AiConsentDialog(
            onAgree = {
                showConsentDialog = false
                onGiveAiConsent()
            },
            onDecline = { showConsentDialog = false },
        )
    }
}

@Composable
private fun ResultBody(
    uiState: RiskResultUiState,
    assessment: RiskAssessment,
    onExplain: () -> Unit,
    onAskMore: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val inspection = LocalInspectionMode.current
    val visibleState = remember { MutableTransitionState(inspection).apply { targetState = true } }
    Box(modifier = modifier.fillMaxSize().verticalScroll(rememberScrollState()), contentAlignment = Alignment.TopCenter) {
        Column(
            modifier = Modifier.widthIn(max = 640.dp).fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Section(visibleState, index = 0) { GaugeCard(assessment) }
            Section(visibleState, index = 1) { StatTiles(assessment) }
            Section(visibleState, index = 2) {
                AiExplanationCard(
                    state = uiState.aiExplanation,
                    isOffline = uiState.isOffline,
                    onExplain = onExplain,
                    onAskMore = onAskMore,
                )
            }
            if (uiState.rules.isNotEmpty() || uiState.otherReasons.isNotEmpty()) {
                Section(visibleState, index = 3) { TechnicalDetailCard(uiState.rules, uiState.otherReasons) }
            }
            if (uiState.recommendations.isNotEmpty()) {
                Section(visibleState, index = 4) { RecommendationCard(uiState.recommendations) }
            }
            Section(visibleState, index = 5) { Disclaimer() }
            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
private fun Section(
    visibleState: MutableTransitionState<Boolean>,
    index: Int,
    content: @Composable () -> Unit,
) {
    val delay = index * SECTION_DELAY_MILLIS
    AnimatedVisibility(
        visibleState = visibleState,
        enter = fadeIn(tween(SECTION_DURATION_MILLIS, delayMillis = delay)) +
            slideInVertically(tween(SECTION_DURATION_MILLIS, delayMillis = delay)) { it / 6 },
    ) {
        content()
    }
}

@Composable
private fun ResultCard(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
    ) {
        content()
    }
}

@Composable
private fun GaugeCard(assessment: RiskAssessment) {
    ResultCard {
        Column(
            modifier = Modifier.fillMaxWidth().padding(vertical = 20.dp, horizontal = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            RiskGauge(score = assessment.riskScore, level = assessment.riskLevel)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                assessment.actionZone?.let { ActionZoneBadge(zone = it) }
                MethodChip(method = assessment.method)
            }
        }
    }
}

@Composable
private fun StatTiles(assessment: RiskAssessment) {
    val unavailable = stringResource(R.string.value_unavailable)
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        StatTile(
            value = stringResource(R.string.result_control_value, assessment.controlScore),
            label = stringResource(R.string.result_control_label),
            modifier = Modifier.weight(1f),
        )
        StatTile(
            value = assessment.pefPercent?.let { stringResource(R.string.result_pef_value, it.roundToInt().toString()) }
                ?: unavailable,
            label = stringResource(R.string.result_pef_label),
            modifier = Modifier.weight(1f),
        )
        StatTile(
            value = assessment.pm25?.toPm25Label() ?: unavailable,
            label = stringResource(R.string.result_pm25_label),
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun StatTile(value: String, label: String, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier,
        shape = MaterialTheme.shapes.small,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 12.dp)) {
            Text(value, style = MaterialTheme.typography.titleLarge)
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/**
 * Kartu "Detail teknis" yang bisa dilipat (default terbuka): aturan fuzzy aktif beserta α, atau alasan GINA.
 * Judul mengikuti metode: "(aturan fuzzy)" bila ada aturan fuzzy, selain itu "(GINA)".
 */
@Composable
private fun TechnicalDetailCard(rules: List<FiredRule>, otherReasons: List<String>) {
    var expanded by rememberSaveable { mutableStateOf(true) }
    val rotation by animateFloatAsState(targetValue = if (expanded) 180f else 0f, label = "chevron")
    val title = stringResource(
        if (rules.isNotEmpty()) R.string.result_rules_title_fuzzy else R.string.result_rules_title_gina,
    )
    val stateLabel = stringResource(if (expanded) R.string.result_rules_expanded else R.string.result_rules_collapsed)
    ResultCard {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .clickable(role = Role.Button) { expanded = !expanded }
                    .semantics { stateDescription = stateLabel }
                    .padding(horizontal = 18.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                Icon(
                    Icons.Rounded.KeyboardArrowDown,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.rotate(rotation),
                )
            }
            AnimatedVisibility(
                visible = expanded,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut(),
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(start = 18.dp, end = 18.dp, bottom = 18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    rules.forEach { rule -> RuleRow(rule) }
                    otherReasons.forEach { reason ->
                        Text(reason, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        }
    }
}

@Composable
private fun RuleRow(rule: FiredRule) {
    val level = RiskLevel.entries.firstOrNull { it.name == rule.consequent }
    val barColor = level?.color() ?: MaterialTheme.colorScheme.primary
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(verticalAlignment = Alignment.Top) {
            Text(
                text = stringResource(R.string.result_rule_text, rule.ruleId, rule.description, rule.consequent),
                style = MaterialTheme.typography.labelMedium,
                modifier = Modifier.weight(1f),
            )
            Spacer(Modifier.size(8.dp))
            Text(
                text = stringResource(R.string.result_rule_alpha, rule.strength.toDecimalLabel(digits = 2)),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .background(MaterialTheme.colorScheme.surfaceContainer, CircleShape),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(rule.strength.toFloat().coerceIn(0f, 1f))
                    .fillMaxHeight()
                    .background(barColor, CircleShape),
            )
        }
    }
}

@Composable
private fun RecommendationCard(recommendations: List<String>) {
    ResultCard {
        Column(modifier = Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(stringResource(R.string.result_recommendation_title), style = MaterialTheme.typography.titleMedium)
            recommendations.forEach { recommendation ->
                Row(verticalAlignment = Alignment.Top) {
                    Icon(
                        Icons.Outlined.Lightbulb,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(Modifier.size(10.dp))
                    Text(recommendation, style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
    }
}

@Composable
private fun Disclaimer() {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        Icon(
            Icons.Outlined.Info,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(16.dp),
        )
        Spacer(Modifier.size(6.dp))
        Text(
            text = stringResource(R.string.result_disclaimer),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}

private fun previewState(fuzzy: Boolean): RiskResultUiState = runBlocking {
    val assessments = FakeAsthmaRepository.withSampleData().observeAssessments().first()
    assessments.firstOrNull { (it.riskScore != null) == fuzzy }.toRiskResultUiState()
}

@Preview(name = "Font 1.3", fontScale = 1.3f, showBackground = true)
@PreviewLightDark
@Composable
private fun RiskResultFuzzyPreview() {
    UdarasaTheme {
        RiskResultContent(
            uiState = previewState(fuzzy = true).copy(
                aiExplanation = AiExplanationState.Ready(
                    "Risiko seranganmu hari ini menengah. Asmamu belum sepenuhnya terkontrol bulan ini dan udara di " +
                        "sekitarmu cukup berpolusi. Ikuti langkah zona kuning di rencana aksimu.",
                ),
            ),
            onBack = {},
        )
    }
}

@PreviewLightDark
@Composable
private fun RiskResultGinaPreview() {
    UdarasaTheme {
        RiskResultContent(uiState = previewState(fuzzy = false).copy(isOffline = true), onBack = {})
    }
}
