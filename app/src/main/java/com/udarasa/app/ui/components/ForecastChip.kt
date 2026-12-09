package com.udarasa.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import com.udarasa.app.R
import com.udarasa.app.domain.model.AqiCategory
import com.udarasa.app.ui.simple.simpleLabelRes
import com.udarasa.app.ui.theme.UdarasaTheme

/**
 * Kartu prakiraan satu hari: nama hari, titik warna kategori AQI, PM2.5 maksimum (besar), dan rata-rata (kecil).
 * Pembaca layar membaca satu kalimat utuh, termasuk nama kategori, karena warna saja tidak cukup.
 */
@Composable
fun ForecastChip(
    dayLabel: String,
    maxPm25: Double?,
    averagePm25: Double?,
    category: AqiCategory?,
    modifier: Modifier = Modifier,
    accessibilityDayLabel: String = dayLabel,
) {
    val unavailable = stringResource(R.string.value_unavailable)
    val maxLabel = maxPm25?.toPm25Label() ?: unavailable
    val averageLabel = averagePm25?.toPm25Label() ?: unavailable
    val categoryLabel = category?.let { stringResource(it.simpleLabelRes()) } ?: unavailable
    val description = stringResource(
        R.string.forecast_chip_description, accessibilityDayLabel, maxLabel, averageLabel, categoryLabel,
    )
    Card(
        modifier = modifier
            .widthIn(min = 56.dp)
            .clearAndSetSemantics { contentDescription = description },
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
    ) {
        Column(
            modifier = Modifier.padding(vertical = 12.dp, horizontal = 4.dp).align(Alignment.CenterHorizontally),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(
                text = dayLabel,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Box(
                modifier = Modifier
                    .size(12.dp)
                    .background(category?.color() ?: MaterialTheme.colorScheme.outline, CircleShape),
            )
            Text(text = maxLabel, style = MaterialTheme.typography.titleLarge)
            Text(
                text = stringResource(R.string.unit_pm25),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = stringResource(R.string.forecast_average, averageLabel),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                softWrap = false,
            )
        }
    }
}

@PreviewLightDark
@Composable
private fun ForecastChipPreview() {
    UdarasaTheme {
        Row(
            modifier = Modifier.background(MaterialTheme.colorScheme.background).padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            ForecastChip("Sab", 45.0, 33.0, AqiCategory.TIDAK_SEHAT_SENSITIF)
            ForecastChip("Min", 38.0, 27.0, AqiCategory.TIDAK_SEHAT_SENSITIF)
            ForecastChip("Sen", 28.0, 20.0, AqiCategory.SEDANG)
            ForecastChip("Sel", 7.4, 5.1, AqiCategory.BAIK)
            ForecastChip("Rab", null, null, null)
        }
    }
}
