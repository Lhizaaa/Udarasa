package com.udarasa.app.ui.result

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.animateFloatAsState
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
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.udarasa.app.R
import com.udarasa.app.domain.evaluator.FuzzyExacerbationRiskEvaluator
import com.udarasa.app.domain.evaluator.GinaSymptomControlEvaluator
import com.udarasa.app.domain.fuzzy.AsthmaFuzzyKnowledgeBase
import com.udarasa.app.domain.fuzzy.FiredRule
import com.udarasa.app.domain.model.RiskAssessment
import com.udarasa.app.domain.model.RiskInput
import com.udarasa.app.domain.model.RiskLevel
import com.udarasa.app.ui.LocalShowCalculationDetails
import com.udarasa.app.ui.components.RiskGauge
import com.udarasa.app.ui.components.SimpleStatusCard
import com.udarasa.app.ui.components.color
import com.udarasa.app.ui.components.toPm25Label
import com.udarasa.app.ui.simple.SimpleReason
import com.udarasa.app.ui.simple.SimpleTone
import com.udarasa.app.ui.theme.UdarasaTheme
import com.udarasa.app.util.toDayDateLabel
import com.udarasa.app.util.toDecimalLabel
import com.udarasa.app.util.toLocalDate
import java.time.LocalDate
import java.util.Locale
import kotlin.math.roundToInt

private const val SECTION_DELAY_MILLIS = 80
private const val SECTION_DURATION_MILLIS = 300
private val IndonesianLocale: Locale = Locale.forLanguageTag("id-ID")

@Composable
fun RiskResultScreen(
    viewModel: RiskResultViewModel,
    onNavigateBack: () -> Unit,
    onAskAssistant: (prompt: String, assessmentId: Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val prompt = stringResource(R.string.result_ask_assistant_prompt)
    RiskResultContent(
        uiState = uiState,
        onBack = onNavigateBack,
        modifier = modifier,
        onAskAssistant = { uiState.assessment?.let { onAskAssistant(prompt, it.id) } },
    )
}

/**
 * Hasil Cek sederhana (docs/SIMPLE_UX.md, Figma S05): status → banner darurat → langkah → "Kenapa hasilnya begini?"
 * (default tertutup) → "Tanya Asisten" → disclaimer. Angka, aturan α, dan rekomendasi domain hanya muncul di dalam
 * "Kenapa" saat Detail perhitungan menyala ([LocalShowCalculationDetails], Figma S05b).
 * [initiallyExpanded] hanya untuk Preview.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RiskResultContent(
    uiState: RiskResultUiState,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    onAskAssistant: () -> Unit = {},
    initiallyExpanded: Boolean = false,
) {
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
                onAskAssistant = onAskAssistant,
                initiallyExpanded = initiallyExpanded,
                modifier = Modifier.padding(padding),
            )
        }
    }
}

@Composable
private fun ResultBody(
    uiState: RiskResultUiState,
    assessment: RiskAssessment,
    onAskAssistant: () -> Unit,
    initiallyExpanded: Boolean,
    modifier: Modifier = Modifier,
) {
    val inspection = LocalInspectionMode.current
    val visibleState = remember { MutableTransitionState(inspection).apply { targetState = true } }
    Box(modifier = modifier.fillMaxSize().verticalScroll(rememberScrollState()), contentAlignment = Alignment.TopCenter) {
        Column(
            modifier = Modifier.widthIn(max = 640.dp).fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Section(visibleState, index = 0) {
                SimpleStatusCard(level = assessment.riskLevel, overline = resultOverline(assessment.assessedAt))
            }
            if (uiState.showEmergencyBanner) {
                Section(visibleState, index = 1) { EmergencyBanner() }
            }
            if (uiState.steps.isNotEmpty()) {
                Section(visibleState, index = 2) { StepsCard(uiState.steps) }
            }
            Section(visibleState, index = 3) {
                WhyCard(uiState = uiState, assessment = assessment, initiallyExpanded = initiallyExpanded)
            }
            Section(visibleState, index = 4) { AskAssistantButton(onClick = onAskAssistant) }
            Section(visibleState, index = 5) { Disclaimer() }
            Spacer(Modifier.height(16.dp))
        }
    }
}

/** "Hasil cek hari ini" bila dicek hari ini (zona perangkat), selain itu "Hasil cek · Sabtu, 5 Desember". */
@Composable
private fun resultOverline(assessedAt: Long): String =
    if (assessedAt.toLocalDate() == LocalDate.now()) {
        stringResource(R.string.result_overline_today)
    } else {
        stringResource(R.string.result_overline_date, assessedAt.toDayDateLabel())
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

/** Banner merah "Sesak berat? …" bila tiupan napas sangat menurun (zona MERAH). */
@Composable
private fun EmergencyBanner(modifier: Modifier = Modifier) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(
            containerColor = UdarasaTheme.colors.zoneRedContainer,
            contentColor = UdarasaTheme.colors.onZoneRedContainer,
        ),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.Rounded.WarningAmber, contentDescription = null, tint = UdarasaTheme.colors.zoneRed)
            Spacer(Modifier.size(12.dp))
            Text(
                text = stringResource(R.string.emergency_banner),
                style = MaterialTheme.typography.titleSmall,
            )
        }
    }
}

/** "Yang perlu Anda lakukan": paling banyak 3 langkah dari `simpleSteps`, ikon bohlam (Figma S05). */
@Composable
private fun StepsCard(steps: List<Int>) {
    ResultCard {
        Column(modifier = Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                text = stringResource(R.string.result_recommendation_title),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.semantics { heading() },
            )
            steps.forEach { step -> BulbRow(text = stringResource(step)) }
        }
    }
}

@Composable
private fun BulbRow(text: String) {
    Row(verticalAlignment = Alignment.Top) {
        Icon(
            Icons.Outlined.Lightbulb,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(20.dp),
        )
        Spacer(Modifier.size(10.dp))
        Text(text, style = MaterialTheme.typography.bodyMedium)
    }
}

/**
 * "Kenapa hasilnya begini?" yang bisa dilipat (default tertutup): 3 baris titik warna (gejala, tiupan napas,
 * polusi saat dicek). Detail perhitungan menyala → gauge skor, statistik, metode, aturan α, dan rekomendasi domain.
 */
@Composable
private fun WhyCard(uiState: RiskResultUiState, assessment: RiskAssessment, initiallyExpanded: Boolean) {
    var expanded by rememberSaveable { mutableStateOf(initiallyExpanded) }
    val rotation by animateFloatAsState(targetValue = if (expanded) 180f else 0f, label = "chevron")
    val stateLabel = stringResource(if (expanded) R.string.result_rules_expanded else R.string.result_rules_collapsed)
    val showDetails = LocalShowCalculationDetails.current
    ResultCard {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 56.dp)
                    .clickable(role = Role.Button) { expanded = !expanded }
                    .semantics { stateDescription = stateLabel }
                    .padding(horizontal = 18.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.result_why_title),
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.weight(1f),
                )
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
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    uiState.reasons.forEach { reason -> ReasonRow(reason) }
                    if (showDetails) CalculationDetails(uiState, assessment)
                }
            }
        }
    }
}

@Composable
private fun SimpleTone.color(): Color = when (this) {
    SimpleTone.GOOD -> UdarasaTheme.colors.zoneGreen
    SimpleTone.CAUTION -> UdarasaTheme.colors.zoneYellow
    SimpleTone.ALERT -> UdarasaTheme.colors.zoneRed
    SimpleTone.NEUTRAL -> MaterialTheme.colorScheme.outline
}

/** "● **Gejala:** belum sepenuhnya terkendali" — nilai dikecilkan karena disisipkan setelah label. */
@Composable
private fun ReasonRow(reason: SimpleReason) {
    val label = stringResource(reason.labelRes)
    val value = stringResource(reason.valueRes).lowercase(IndonesianLocale)
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(10.dp).background(reason.tone.color(), CircleShape))
        Spacer(Modifier.size(10.dp))
        Text(
            text = buildAnnotatedString {
                withStyle(SpanStyle(fontWeight = FontWeight.SemiBold)) { append(label) }
                append(' ')
                append(value)
            },
            style = MaterialTheme.typography.bodyMedium,
        )
    }
}

/** Isi Detail perhitungan (Figma S05b): gauge skor, 3 statistik angka, metode, aturan α, rekomendasi domain. */
@Composable
private fun CalculationDetails(uiState: RiskResultUiState, assessment: RiskAssessment) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        HorizontalDivider(modifier = Modifier.padding(top = 4.dp), color = MaterialTheme.colorScheme.outlineVariant)
        Text(
            text = stringResource(R.string.result_detail_pill).uppercase(IndonesianLocale),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier
                .background(MaterialTheme.colorScheme.surfaceContainer, CircleShape)
                .padding(horizontal = 10.dp, vertical = 4.dp),
        )
        RiskGauge(
            score = assessment.riskScore,
            level = assessment.riskLevel,
            modifier = Modifier.align(Alignment.CenterHorizontally),
        )
        StatTiles(assessment)
        Text(
            text = if (assessment.riskScore != null) {
                stringResource(R.string.result_method_fuzzy, assessment.method, AsthmaFuzzyKnowledgeBase.rules.size)
            } else {
                stringResource(R.string.result_method, assessment.method)
            },
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        uiState.rules.forEach { rule -> RuleRow(rule) }
        uiState.otherReasons.forEach { reason ->
            Text(reason, style = MaterialTheme.typography.bodySmall)
        }
        if (uiState.recommendations.isNotEmpty()) {
            Text(
                text = stringResource(R.string.result_domain_recommendation_title),
                style = MaterialTheme.typography.titleSmall,
                modifier = Modifier.padding(top = 4.dp),
            )
            uiState.recommendations.forEach { recommendation ->
                Text(
                    text = recommendation,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun StatTiles(assessment: RiskAssessment) {
    val unavailable = stringResource(R.string.value_unavailable)
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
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
    Column(
        modifier = modifier
            .background(MaterialTheme.colorScheme.surfaceContainer, MaterialTheme.shapes.small)
            .padding(horizontal = 10.dp, vertical = 10.dp),
    ) {
        Text(value, style = MaterialTheme.typography.titleLarge)
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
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

/** Tombol garis "Tanya Asisten" → tab Asisten dengan prompt penjelasan hasil cek ini. */
@Composable
private fun AskAssistantButton(onClick: () -> Unit) {
    OutlinedButton(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
        contentPadding = ButtonDefaults.ButtonWithIconContentPadding,
    ) {
        Icon(Icons.Rounded.ChatBubbleOutline, contentDescription = null, modifier = Modifier.size(ButtonDefaults.IconSize))
        Spacer(Modifier.size(ButtonDefaults.IconSpacing))
        Text(stringResource(R.string.result_ask_assistant))
    }
}

@Composable
private fun Disclaimer() {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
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
            textAlign = TextAlign.Start,
        )
    }
}

/**
 * Contoh Hasil Cek dari evaluator asli: Aman (0, 95 %, 10), Hati-hati (1, 75 %, 45), Waspada dengan tiupan napas baik
 * (4, 85 %, 10), Waspada + zona MERAH/banner darurat (4, 40 %, 100), dan cadangan GINA tanpa tiupan napas/polusi.
 */
private class RiskResultPreviewProvider : PreviewParameterProvider<RiskResultUiState> {
    private val fuzzy = FuzzyExacerbationRiskEvaluator(AsthmaFuzzyKnowledgeBase.createEngine())

    override val values: Sequence<RiskResultUiState> = sequenceOf(
        fuzzy.evaluate(RiskInput(controlScore = 0, pefPercent = 95.0, pm25 = 10.0)),
        fuzzy.evaluate(RiskInput(controlScore = 1, pefPercent = 75.0, pm25 = 45.0)),
        fuzzy.evaluate(RiskInput(controlScore = 4, pefPercent = 85.0, pm25 = 10.0)),
        fuzzy.evaluate(RiskInput(controlScore = 4, pefPercent = 40.0, pm25 = 100.0)),
        GinaSymptomControlEvaluator().evaluate(RiskInput(controlScore = 2, pefPercent = null, pm25 = null)),
    ).map { it.copy(id = 1L).toRiskResultUiState() }
}

@PreviewLightDark
@Composable
private fun RiskResultSimplePreview(@PreviewParameter(RiskResultPreviewProvider::class) uiState: RiskResultUiState) {
    UdarasaTheme {
        RiskResultContent(uiState = uiState, onBack = {})
    }
}

@PreviewLightDark
@Composable
private fun RiskResultDetailPreview(@PreviewParameter(RiskResultPreviewProvider::class) uiState: RiskResultUiState) {
    UdarasaTheme {
        CompositionLocalProvider(LocalShowCalculationDetails provides true) {
            RiskResultContent(uiState = uiState, onBack = {}, initiallyExpanded = true)
        }
    }
}

@Preview(name = "Font 1.3", fontScale = 1.3f, showBackground = true)
@Composable
private fun RiskResultFontScalePreview() {
    UdarasaTheme {
        RiskResultContent(
            uiState = RiskResultPreviewProvider().values.elementAt(3),
            onBack = {},
            initiallyExpanded = true,
        )
    }
}
