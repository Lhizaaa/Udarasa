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
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.udarasa.app.R
import com.udarasa.app.domain.model.Pm25Band
import com.udarasa.app.ui.LocalShowCalculationDetails
import com.udarasa.app.ui.simple.shortLabelRes
import com.udarasa.app.ui.theme.UdarasaTheme
import java.util.Locale

/**
 * Kartu perkiraan satu hari: nama hari, titik warna, dan kata pendek dari pita PM2.5
 * maksimum harian ([Pm25Band]: Baik / Sedang / Buruk, sama dengan legenda strip). PM2.5 maks & rata-rata (µg/m³)
 * hanya saat Detail perhitungan. Pembaca layar membaca satu kalimat utuh berisi nama hari dan kata polusi
 * (Detail perhitungan: + angka), karena warna saja tidak cukup.
 *
 * Kartu prakiraan polusi satu hari.
 */
@Composable
fun ForecastChip(
    dayLabel: String,
    maxPm25: Double?,
    averagePm25: Double?,
    modifier: Modifier = Modifier,
    accessibilityDayLabel: String = dayLabel,
) {
    val showDetails = LocalShowCalculationDetails.current
    val band = maxPm25?.let(Pm25Band::fromPm25)
    val unavailable = stringResource(R.string.value_unavailable)
    val bandLabel = band?.let { stringResource(it.shortLabelRes()) } ?: unavailable
    val maxLabel = maxPm25?.toPm25Label() ?: unavailable
    val averageLabel = averagePm25?.toPm25Label() ?: unavailable
    val description = if (showDetails) {
        stringResource(R.string.forecast_chip_description, accessibilityDayLabel, maxLabel, averageLabel, bandLabel)
    } else {
        stringResource(R.string.forecast_chip_description_simple, accessibilityDayLabel, bandLabel.lowercase(IndonesianLocale))
    }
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
                    .background(band?.color() ?: MaterialTheme.colorScheme.outline, CircleShape),
            )
            Text(
                text = bandLabel,
                style = MaterialTheme.typography.titleSmall.copy(fontSize = 13.sp),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (showDetails) {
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
}

private val IndonesianLocale: Locale = Locale.forLanguageTag("id")

@Composable
private fun ForecastChipRow() {
    Row(
        modifier = Modifier.background(MaterialTheme.colorScheme.background).padding(16.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        ForecastChip("Sab", 45.0, 33.0)
        ForecastChip("Min", 80.0, 52.0)
        ForecastChip("Sen", 28.0, 20.0)
        ForecastChip("Sel", 7.4, 5.1)
        ForecastChip("Rab", null, null)
    }
}

@PreviewLightDark
@Composable
private fun ForecastChipPreview() {
    UdarasaTheme {
        Column {
            ForecastChipRow()
            CompositionLocalProvider(LocalShowCalculationDetails provides true) { ForecastChipRow() }
        }
    }
}
