package com.udarasa.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.DirectionsWalk
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import com.udarasa.app.R
import com.udarasa.app.domain.activity.ActivityWindowCalculator
import com.udarasa.app.domain.evaluator.GinaSymptomControlEvaluator
import com.udarasa.app.domain.model.ActivityAdvice
import com.udarasa.app.domain.model.ActivityAdviceStatus
import com.udarasa.app.domain.model.ActivityWindow
import com.udarasa.app.domain.model.AirQuality
import com.udarasa.app.domain.model.HourlyPm25
import com.udarasa.app.domain.model.Pm25Band
import com.udarasa.app.domain.model.RiskInput
import com.udarasa.app.ui.theme.UdarasaTheme
import com.udarasa.app.util.HOUR_MILLIS
import com.udarasa.app.util.toLocalDate
import com.udarasa.app.util.toTimeLabel
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import kotlin.math.roundToInt

private val ActivityDurations = listOf(1, 2, 3)
private const val STRIP_SCALE_MAX_PM25 = 75.0
private const val STRIP_LABEL_EVERY = 3
private val StripMinBarHeight = 12.dp
private val StripMaxBarHeight = 48.dp
private val StripGap = 3.dp
private val StripInset = 3.dp

/**
 * Kartu "Waktu terbaik aktivitas luar" (Figma "07 Udara"): rentang terbaik + pill status, teks saran, pilihan durasi
 * 1/2/3 jam, strip PM2.5 per jam, jendela yang dihindari, dan footer "bukan AI". Isinya dihitung kode
 * ([ActivityWindowCalculator]); kartu ini hanya menampilkan.
 */
@Composable
fun ActivityWindowCard(
    advice: ActivityAdvice,
    onDurationChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
    zoneId: ZoneId = ZoneId.systemDefault(),
) {
    val best = advice.bestWindow
    val isTomorrow = best != null && ActivityWindowFormatter.dayOffset(best, advice.generatedAt, zoneId) == 1
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Header(durationHours = advice.durationHours, isTomorrow = isTomorrow)
            if (best != null && advice.status != ActivityAdviceStatus.NO_DATA) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    itemVerticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = activityWindowLabel(best, advice.generatedAt, zoneId),
                        style = MaterialTheme.typography.titleLarge,
                    )
                    StatusPill(status = advice.status)
                }
            }
            Text(text = statusText(advice, zoneId), style = MaterialTheme.typography.bodyMedium)
            DurationChips(selected = advice.durationHours, onDurationChange = onDurationChange)
            if (advice.hours.isNotEmpty()) {
                Pm25HourlyStrip(hours = advice.hours, highlight = best, zoneId = zoneId)
                StripLegend()
            }
            advice.avoidWindow?.let { avoid -> AvoidRow(avoid, advice.generatedAt, zoneId) }
            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
            Text(
                text = stringResource(R.string.activity_footer),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/**
 * Strip PM2.5 per jam (jam berjalan s.d. 19.00 pada hari jendela terbaik): tinggi batang sebanding PM2.5 (skala 75),
 * warna [Pm25Band], jendela terbaik dibingkai `primary`, label tiap 3 jam. Pembaca layar mendapat ringkasan teks.
 */
@Composable
fun Pm25HourlyStrip(
    hours: List<HourlyPm25>,
    highlight: ActivityWindow?,
    modifier: Modifier = Modifier,
    zoneId: ZoneId = ZoneId.systemDefault(),
) {
    val day = (highlight?.startAt ?: hours.firstOrNull()?.time)?.toLocalDate(zoneId)
    val shown = hours.filter { it.time.toLocalDate(zoneId) == day }
    if (shown.isEmpty()) return

    val from = shown.first().time.toTimeLabel(zoneId)
    val until = (shown.last().time + HOUR_MILLIS).toTimeLabel(zoneId)
    val description = highlight?.let {
        stringResource(
            R.string.activity_strip_description,
            from,
            until,
            ActivityWindowFormatter.timeRange(it, zoneId),
            it.maxPm25.roundToInt(),
        )
    } ?: stringResource(R.string.activity_strip_description_no_window, from, until)

    val colors = UdarasaTheme.colors
    val bandColors = mapOf(
        Pm25Band.BAIK to colors.aqiBaik,
        Pm25Band.SEDANG to colors.aqiSedang,
        Pm25Band.BURUK to colors.aqiTidakSehatSensitif,
        Pm25Band.SANGAT_BURUK to colors.aqiTidakSehat,
    )
    val emptyColor = MaterialTheme.colorScheme.surfaceContainer
    val frameColor = MaterialTheme.colorScheme.primary

    Column(
        modifier = modifier.fillMaxWidth().clearAndSetSemantics { contentDescription = description },
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Canvas(modifier = Modifier.fillMaxWidth().height(StripMaxBarHeight + StripInset * 2)) {
            val inset = StripInset.toPx()
            val gap = StripGap.toPx()
            val barWidth = (size.width - inset * 2 - gap * (shown.size - 1)) / shown.size
            val bottom = size.height - inset
            fun barLeft(index: Int) = inset + index * (barWidth + gap)
            fun barHeight(pm25: Double?): Float {
                val ratio = ((pm25 ?: 0.0) / STRIP_SCALE_MAX_PM25).coerceIn(0.0, 1.0).toFloat()
                return StripMinBarHeight.toPx() + ratio * (StripMaxBarHeight - StripMinBarHeight).toPx()
            }

            shown.forEachIndexed { index, hour ->
                val height = barHeight(hour.pm25)
                val color = hour.pm25?.let { bandColors.getValue(Pm25Band.fromPm25(it)) } ?: emptyColor
                drawRoundRect(
                    color = color,
                    topLeft = Offset(barLeft(index), bottom - height),
                    size = Size(barWidth, height),
                    cornerRadius = CornerRadius(4.dp.toPx()),
                )
            }

            highlight?.let { window ->
                val indices = shown.indices.filter { shown[it].time >= window.startAt && shown[it].time < window.endAt }
                if (indices.isNotEmpty()) {
                    val tallest = indices.maxOf { barHeight(shown[it].pm25) }
                    val stroke = 2.dp.toPx()
                    val left = barLeft(indices.first()) - inset + stroke / 2
                    val right = barLeft(indices.last()) + barWidth + inset - stroke / 2
                    val top = bottom - tallest - inset + stroke / 2
                    drawRoundRect(
                        color = frameColor,
                        topLeft = Offset(left, top),
                        size = Size(right - left, size.height - stroke / 2 - top),
                        cornerRadius = CornerRadius(8.dp.toPx()),
                        style = Stroke(width = stroke),
                    )
                }
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = StripInset),
            horizontalArrangement = Arrangement.spacedBy(StripGap),
        ) {
            shown.forEachIndexed { index, hour ->
                Box(modifier = Modifier.weight(1f)) {
                    if (index % STRIP_LABEL_EVERY == 0) {
                        Text(
                            text = hour.time.toTimeLabel(zoneId).substringBefore('.'),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            softWrap = false,
                        )
                    }
                }
            }
        }
    }
}

/** "07.00–09.00", atau "Besok 06.00–08.00" (dalam kalimat: "besok …") bila jendela jatuh esok hari. */
@Composable
internal fun activityWindowLabel(window: ActivityWindow, now: Long, zoneId: ZoneId, inline: Boolean = false): String {
    val range = ActivityWindowFormatter.timeRange(window, zoneId)
    return when {
        ActivityWindowFormatter.dayOffset(window, now, zoneId) != 1 -> range
        inline -> stringResource(R.string.activity_range_tomorrow_inline, range)
        else -> stringResource(R.string.activity_range_tomorrow, range)
    }
}

@Composable
private fun Header(durationHours: Int, isTomorrow: Boolean) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier.size(40.dp).background(MaterialTheme.colorScheme.primaryContainer, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                Icons.AutoMirrored.Rounded.DirectionsWalk,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.size(22.dp),
            )
        }
        Spacer(Modifier.width(12.dp))
        Column {
            Text(stringResource(R.string.activity_title), style = MaterialTheme.typography.titleMedium)
            Text(
                text = stringResource(
                    if (isTomorrow) R.string.activity_subtitle_tomorrow else R.string.activity_subtitle_today,
                    durationHours,
                ),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun statusText(advice: ActivityAdvice, zoneId: ZoneId): String {
    val time = advice.bestWindow?.let { activityWindowLabel(it, advice.generatedAt, zoneId, inline = true) }
    return when {
        advice.status == ActivityAdviceStatus.POSTPONE_HEALTH -> stringResource(R.string.activity_status_postpone)
        time == null -> stringResource(R.string.activity_status_no_data)
        advice.status == ActivityAdviceStatus.RECOMMENDED -> stringResource(R.string.activity_status_recommended, time)
        advice.status == ActivityAdviceStatus.CAUTION -> stringResource(R.string.activity_status_caution, time)
        advice.status == ActivityAdviceStatus.STAY_INDOOR -> stringResource(R.string.activity_status_stay_indoor, time)
        else -> stringResource(R.string.activity_status_no_data)
    }
}

/** Pill status (labelSmall kapital); warna zona selalu disertai teks. Tidak tampil untuk NO_DATA. */
@Composable
private fun StatusPill(status: ActivityAdviceStatus) {
    val colors = UdarasaTheme.colors
    val (labelRes, container, content, dot) = when (status) {
        ActivityAdviceStatus.RECOMMENDED -> PillStyle(
            R.string.activity_pill_recommended, colors.zoneGreenContainer, colors.onZoneGreenContainer, colors.zoneGreen,
        )
        ActivityAdviceStatus.CAUTION -> PillStyle(
            R.string.activity_pill_caution, colors.zoneYellowContainer, colors.onZoneYellowContainer, colors.zoneYellow,
        )
        ActivityAdviceStatus.STAY_INDOOR -> PillStyle(
            R.string.activity_pill_stay_indoor, colors.zoneRedContainer, colors.onZoneRedContainer, colors.zoneRed,
        )
        ActivityAdviceStatus.POSTPONE_HEALTH -> PillStyle(
            R.string.activity_pill_postpone, colors.zoneRedContainer, colors.onZoneRedContainer, colors.zoneRed,
        )
        ActivityAdviceStatus.NO_DATA -> return
    }
    Row(
        modifier = Modifier.background(container, CircleShape).padding(horizontal = 10.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(8.dp).background(dot, CircleShape))
        Spacer(Modifier.width(6.dp))
        Text(text = stringResource(labelRes), style = MaterialTheme.typography.labelSmall, color = content)
    }
}

private data class PillStyle(val labelRes: Int, val container: Color, val content: Color, val dot: Color)

@Composable
private fun DurationChips(selected: Int, onDurationChange: (Int) -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        ActivityDurations.forEach { hours ->
            val isSelected = hours == selected
            FilterChip(
                selected = isSelected,
                onClick = { onDurationChange(hours) },
                label = { Text(stringResource(R.string.activity_duration, hours)) },
                leadingIcon = if (isSelected) {
                    { Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(18.dp)) }
                } else {
                    null
                },
            )
        }
    }
}

@Composable
private fun StripLegend() {
    val colors = UdarasaTheme.colors
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        listOf(
            colors.aqiBaik to R.string.activity_legend_good,
            colors.aqiSedang to R.string.activity_legend_moderate,
            colors.aqiTidakSehatSensitif to R.string.activity_legend_poor,
        ).forEach { (color, labelRes) ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(8.dp).background(color, CircleShape))
                Spacer(Modifier.width(4.dp))
                Text(
                    text = stringResource(labelRes),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun AvoidRow(avoid: ActivityWindow, now: Long, zoneId: ZoneId) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
            Icons.Rounded.WarningAmber,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(18.dp),
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = stringResource(
                R.string.activity_avoid,
                activityWindowLabel(avoid, now, zoneId, inline = true),
                avoid.maxPm25.roundToInt(),
            ),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/** PM2.5 per jam 06.00–19.00 contoh mockup Figma "07 Udara" (terbaik 13.00–15.00, hindari 18.00–20.00). */
private val MockupPm25 = listOf(48.0, 45.0, 40.0, 34.0, 26.0, 20.0, 16.0, 14.0, 15.0, 18.0, 24.0, 33.0, 42.0, 46.0)

/**
 * Saran contoh untuk Preview: prakiraan per jam hari ini mulai 06.00 dihitung [ActivityWindowCalculator] dengan
 * "sekarang" pukul 07.00 (agar tidak bergantung jam saat Preview dibuat). [controlScore] membuat penilaian GINA contoh.
 */
internal fun previewActivityAdvice(
    pm25ByHour: List<Double?> = MockupPm25,
    controlScore: Int? = null,
    durationHours: Int = 2,
    zoneId: ZoneId = ZoneId.systemDefault(),
): ActivityAdvice {
    val today = LocalDate.now(zoneId)
    fun at(hour: Int) = today.atTime(LocalTime.of(hour, 0)).atZone(zoneId).toInstant().toEpochMilli()
    val forecast = pm25ByHour.mapIndexed { index, pm25 ->
        AirQuality(
            latitude = 0.0,
            longitude = 0.0,
            observedAt = at(6 + index),
            pm25 = pm25,
            pm10 = null,
            usAqi = null,
            isForecast = true,
            source = "preview",
        )
    }
    val assessment = controlScore?.let { GinaSymptomControlEvaluator().evaluate(RiskInput(it, null, null)) }
    return ActivityWindowCalculator(zoneId).calculate(forecast, now = at(7), durationHours, assessment)
}

@PreviewLightDark
@Composable
private fun ActivityWindowCardPreview() {
    UdarasaTheme {
        Surface(color = MaterialTheme.colorScheme.background) {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                ActivityWindowCard(previewActivityAdvice(), onDurationChange = {})
                ActivityWindowCard(previewActivityAdvice(controlScore = 2), onDurationChange = {})
                ActivityWindowCard(previewActivityAdvice(pm25ByHour = (6..19).map { 40.0 + it }), onDurationChange = {})
                ActivityWindowCard(previewActivityAdvice(controlScore = 4), onDurationChange = {})
                ActivityWindowCard(previewActivityAdvice(pm25ByHour = emptyList()), onDurationChange = {})
            }
        }
    }
}

@Preview(name = "Font 1.3", fontScale = 1.3f, showBackground = true)
@Composable
private fun ActivityWindowCardFontScalePreview() {
    UdarasaTheme {
        ActivityWindowCard(previewActivityAdvice(controlScore = 2), onDurationChange = {}, modifier = Modifier.padding(16.dp))
    }
}
