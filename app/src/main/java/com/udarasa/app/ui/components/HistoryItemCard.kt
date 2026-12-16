package com.udarasa.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import com.udarasa.app.R
import com.udarasa.app.domain.evaluator.FuzzyExacerbationRiskEvaluator
import com.udarasa.app.domain.evaluator.GinaSymptomControlEvaluator
import com.udarasa.app.domain.fuzzy.AsthmaFuzzyKnowledgeBase
import com.udarasa.app.domain.model.RiskAssessment
import com.udarasa.app.domain.model.RiskInput
import com.udarasa.app.domain.model.RiskLevel
import com.udarasa.app.ui.LocalShowCalculationDetails
import com.udarasa.app.ui.simple.statusLabelRes
import com.udarasa.app.ui.theme.UdarasaTheme
import com.udarasa.app.util.toShortDayDateLabel
import com.udarasa.app.util.toTimeLabel
import java.time.ZoneId
import kotlin.math.roundToInt

/** Latar lembut level risiko (container zona hijau/kuning/merah). */
@Composable
fun RiskLevel.containerColor(): Color = when (this) {
    RiskLevel.RENDAH -> UdarasaTheme.colors.zoneGreenContainer
    RiskLevel.MENENGAH -> UdarasaTheme.colors.zoneYellowContainer
    RiskLevel.TINGGI -> UdarasaTheme.colors.zoneRedContainer
}

/**
 * Baris riwayat hasil cek (Figma S08): kotak warna level, kata status, lalu "Sab, 5 Des · 07.12".
 * Skor (atau "–" untuk metode GINA) di dalam kotak dan metode ringkas hanya tampil saat Detail perhitungan menyala.
 */
@Composable
fun HistoryItemCard(
    assessment: RiskAssessment,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val level = assessment.riskLevel
    val showDetails = LocalShowCalculationDetails.current
    val methodLabel = if (showDetails) {
        stringResource(if (assessment.riskScore != null) R.string.history_method_fuzzy else R.string.history_method_gina)
    } else {
        null
    }
    val status = stringResource(level.statusLabelRes())
    val detail = historyItemDetail(assessment.assessedAt, ZoneId.systemDefault(), methodLabel)
    val description = stringResource(R.string.history_item_description, status, detail)
    Card(
        onClick = onClick,
        modifier = modifier.fillMaxWidth().clearAndSetSemantics {
            contentDescription = description
            role = Role.Button
            onClick { onClick(); true }
        },
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier.size(48.dp).background(level.containerColor(), MaterialTheme.shapes.small),
                contentAlignment = Alignment.Center,
            ) {
                if (showDetails) {
                    Text(
                        text = assessment.riskScore?.roundToInt()?.toString() ?: stringResource(R.string.value_unavailable),
                        style = MaterialTheme.typography.titleMedium,
                        color = level.onContainerColor(),
                    )
                }
            }
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(text = status, style = MaterialTheme.typography.titleMedium)
                Text(
                    text = detail,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Icon(
                Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/** "Sab, 5 Des · 07.12", ditambah " · Fuzzy"/" · GINA" bila [methodLabel] diisi (Detail perhitungan). */
internal fun historyItemDetail(assessedAt: Long, zone: ZoneId, methodLabel: String?): String =
    listOfNotNull(assessedAt.toShortDayDateLabel(zone), assessedAt.toTimeLabel(zone), methodLabel).joinToString(" · ")

@PreviewLightDark
@Composable
private fun HistoryItemCardPreview() {
    HistoryItemCardSamples()
}

@Preview(name = "Detail perhitungan menyala")
@Composable
private fun HistoryItemCardDetailsPreview() {
    CompositionLocalProvider(LocalShowCalculationDetails provides true) { HistoryItemCardSamples() }
}

@Composable
private fun HistoryItemCardSamples() {
    val now = 1_796_418_000_000L
    val fuzzy = FuzzyExacerbationRiskEvaluator(AsthmaFuzzyKnowledgeBase.createEngine())
    val gina = GinaSymptomControlEvaluator()
    UdarasaTheme {
        Column(
            modifier = Modifier.background(MaterialTheme.colorScheme.background).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            HistoryItemCard(fuzzy.evaluate(RiskInput(1, 75.0, 45.0)).copy(id = 1, assessedAt = now), {})
            HistoryItemCard(fuzzy.evaluate(RiskInput(4, 40.0, 100.0)).copy(id = 2, assessedAt = now - 86_400_000), {})
            HistoryItemCard(gina.evaluate(RiskInput(0, null, null)).copy(id = 3, assessedAt = now - 5 * 86_400_000L), {})
        }
    }
}
