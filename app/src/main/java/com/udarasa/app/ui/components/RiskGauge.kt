package com.udarasa.app.ui.components

import androidx.annotation.StringRes
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import com.udarasa.app.R
import com.udarasa.app.domain.model.RiskLevel
import com.udarasa.app.ui.theme.UdarasaTheme
import com.udarasa.app.util.toDecimalLabel
import kotlin.math.cos
import kotlin.math.sin

@StringRes
fun RiskLevel.labelRes(): Int = when (this) {
    RiskLevel.RENDAH -> R.string.risk_level_low
    RiskLevel.MENENGAH -> R.string.risk_level_medium
    RiskLevel.TINGGI -> R.string.risk_level_high
}

/** Warna utama level risiko (zona hijau/kuning/merah). */
@Composable
fun RiskLevel.color(): Color = when (this) {
    RiskLevel.RENDAH -> UdarasaTheme.colors.zoneGreen
    RiskLevel.MENENGAH -> UdarasaTheme.colors.zoneYellow
    RiskLevel.TINGGI -> UdarasaTheme.colors.zoneRed
}

/** Warna teks level di atas `surface` (lebih gelap/terang dari warna zona agar kontras ≥ 4,5:1). */
@Composable
fun RiskLevel.onContainerColor(): Color = when (this) {
    RiskLevel.RENDAH -> UdarasaTheme.colors.onZoneGreenContainer
    RiskLevel.MENENGAH -> UdarasaTheme.colors.onZoneYellowContainer
    RiskLevel.TINGGI -> UdarasaTheme.colors.onZoneRedContainer
}

/**
 * Gauge setengah lingkaran skor risiko 0–100. Busur bergradasi hijau→kuning→merah dengan knob di ujung nilai;
 * skor dianimasikan dari 0 dan dapat "bernapas" pelan di Beranda. Skor null (metode GINA) hanya menampilkan level.
 */
@Composable
fun RiskGauge(
    score: Double?,
    level: RiskLevel,
    modifier: Modifier = Modifier,
    breathing: Boolean = false,
) {
    var target by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(score) { target = (score ?: 0.0).toFloat().coerceIn(0f, 100f) }
    val animatedScore by animateFloatAsState(
        targetValue = target,
        animationSpec = tween(durationMillis = 900, easing = FastOutSlowInEasing),
        label = "riskScore",
    )

    val breathScale = if (breathing) {
        val transition = rememberInfiniteTransition(label = "breathing")
        val value by transition.animateFloat(
            initialValue = 1f,
            targetValue = 1.02f,
            animationSpec = infiniteRepeatable(tween(2000, easing = LinearEasing), RepeatMode.Reverse),
            label = "breathScale",
        )
        value
    } else {
        1f
    }

    val levelText = stringResource(R.string.risk_label, stringResource(level.labelRes())).uppercase()
    val description = if (score != null) {
        stringResource(R.string.gauge_content_description, score.toDecimalLabel(), stringResource(level.labelRes()))
    } else {
        stringResource(R.string.gauge_content_description_no_score, stringResource(level.labelRes()))
    }

    val trackColor = MaterialTheme.colorScheme.surfaceContainer
    val knobFill = MaterialTheme.colorScheme.surface
    val levelColor = level.color()
    val gradient = listOf(
        UdarasaTheme.colors.zoneGreen,
        UdarasaTheme.colors.zoneYellow,
        UdarasaTheme.colors.zoneRed,
    )

    Column(
        modifier = modifier
            .scale(breathScale)
            .semantics(mergeDescendants = true) { contentDescription = description },
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(modifier = Modifier.size(width = 240.dp, height = 140.dp), contentAlignment = Alignment.BottomCenter) {
            Canvas(modifier = Modifier.size(width = 240.dp, height = 140.dp)) {
                val strokeWidth = 18.dp.toPx()
                val knobRadius = 12.dp.toPx()
                val inset = strokeWidth / 2 + knobRadius / 2
                val diameter = size.width - inset * 2
                val topLeft = Offset(inset, inset)
                val arcSize = Size(diameter, diameter)
                val center = Offset(size.width / 2, inset + diameter / 2)

                drawArc(
                    color = trackColor,
                    startAngle = 180f,
                    sweepAngle = 180f,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
                )
                if (score != null && animatedScore > 0f) {
                    val brush = Brush.sweepGradient(
                        0.0f to gradient[2],
                        0.5f to gradient[0],
                        0.75f to gradient[1],
                        1.0f to gradient[2],
                        center = center,
                    )
                    val sweep = animatedScore / 100f * 180f
                    drawArc(
                        brush = brush,
                        startAngle = 180f,
                        sweepAngle = sweep,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
                    )
                    val angle = Math.toRadians((180f + sweep).toDouble())
                    val radius = diameter / 2
                    val knobCenter = Offset(
                        x = center.x + (radius * cos(angle)).toFloat(),
                        y = center.y + (radius * sin(angle)).toFloat(),
                    )
                    drawCircle(color = knobFill, radius = knobRadius, center = knobCenter)
                    drawCircle(
                        color = levelColor,
                        radius = knobRadius - 2.5.dp.toPx(),
                        center = knobCenter,
                        style = Stroke(width = 5.dp.toPx()),
                    )
                }
            }
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(bottom = 4.dp),
            ) {
                if (score != null) {
                    Text(
                        text = animatedScore.toDouble().toDecimalLabel(),
                        style = MaterialTheme.typography.displayLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
                Text(
                    text = levelText,
                    style = if (score != null) MaterialTheme.typography.labelSmall else MaterialTheme.typography.titleLarge,
                    color = level.onContainerColor(),
                )
            }
        }
        Row(modifier = Modifier.width(240.dp).padding(horizontal = 12.dp)) {
            Text(
                text = stringResource(R.string.gauge_min),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.weight(1f))
            Text(
                text = stringResource(R.string.gauge_max),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@PreviewLightDark
@Composable
private fun RiskGaugePreview() {
    UdarasaTheme {
        Surface {
            Column(modifier = Modifier.fillMaxWidth().padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                RiskGauge(score = 58.66, level = RiskLevel.MENENGAH)
                RiskGauge(score = null, level = RiskLevel.RENDAH)
            }
        }
    }
}
