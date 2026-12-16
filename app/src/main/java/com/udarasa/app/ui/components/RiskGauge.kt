package com.udarasa.app.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import com.udarasa.app.ui.simple.statusLabelRes
import com.udarasa.app.ui.theme.UdarasaTheme
import com.udarasa.app.util.toDecimalLabel
import kotlin.math.cos
import kotlin.math.sin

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

/** Titik tengah rentang level pada kurva output (RENDAH 0–35, MENENGAH 35–65, TINGGI 65–100). */
/** Label di bawah skor (Figma S05b "RISIKO MENENGAH"); hanya tampil di Detail perhitungan, jadi boleh memakai istilah teknis. */
private fun RiskLevel.gaugeRiskLabelRes(): Int = when (this) {
    RiskLevel.RENDAH -> R.string.gauge_risk_low
    RiskLevel.MENENGAH -> R.string.gauge_risk_medium
    RiskLevel.TINGGI -> R.string.gauge_risk_high
}

private fun RiskLevel.midpointScore(): Float = when (this) {
    RiskLevel.RENDAH -> 20f
    RiskLevel.MENENGAH -> 50f
    RiskLevel.TINGGI -> 80f
}

/**
 * Gauge setengah lingkaran skor risiko 0–100 (280×176 dp sesuai Figma). Busur bergradasi hijau→kuning→merah
 * dengan knob di ujung nilai; skor dianimasikan dari 0 dan dapat "bernapas" pelan di Beranda.
 * Skor null (metode GINA) tetap menggambar busur polos 60% sampai titik tengah level tanpa angka, karena
 * kontrol gejala tidak menghasilkan skor; [onRecordPefClick] menampilkan ajakan mencatat PEF untuk skor lengkap.
 */
@Composable
fun RiskGauge(
    score: Double?,
    level: RiskLevel,
    modifier: Modifier = Modifier,
    breathing: Boolean = false,
    onRecordPefClick: (() -> Unit)? = null,
) {
    var target by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(score, level) { target = score?.toFloat()?.coerceIn(0f, 100f) ?: level.midpointScore() }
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
            animationSpec = infiniteRepeatable(tween(2000, easing = FastOutSlowInEasing), RepeatMode.Reverse),
            label = "breathScale",
        )
        value
    } else {
        1f
    }

    val levelText = stringResource(level.statusLabelRes()).uppercase()
    val riskText = stringResource(level.gaugeRiskLabelRes()).uppercase()
    val description = if (score != null) {
        stringResource(R.string.gauge_content_description, score.toDecimalLabel(), stringResource(level.statusLabelRes()))
    } else {
        stringResource(R.string.gauge_content_description_no_score, stringResource(level.statusLabelRes()))
    }

    val trackColor = MaterialTheme.colorScheme.surfaceContainer
    val knobFill = MaterialTheme.colorScheme.surface
    val levelColor = level.color()
    val gradient = listOf(
        UdarasaTheme.colors.zoneGreen,
        UdarasaTheme.colors.zoneYellow,
        UdarasaTheme.colors.zoneRed,
    )

    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            modifier = Modifier
                .size(width = 280.dp, height = 176.dp)
                .scale(breathScale)
                .semantics(mergeDescendants = true) { contentDescription = description },
        ) {
            Canvas(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .offset(y = 6.dp)
                    .size(width = 240.dp, height = 140.dp),
            ) {
                val strokeWidth = 18.dp.toPx()
                val knobRadius = 12.dp.toPx()
                val inset = strokeWidth / 2 + knobRadius / 2
                val diameter = size.width - inset * 2
                val topLeft = Offset(inset, inset)
                val arcSize = Size(diameter, diameter)
                val center = Offset(size.width / 2, inset + diameter / 2)
                val stroke = Stroke(width = strokeWidth, cap = StrokeCap.Round)

                drawArc(
                    color = trackColor,
                    startAngle = 180f,
                    sweepAngle = 180f,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = stroke,
                )
                if (animatedScore > 0f) {
                    val sweep = animatedScore / 100f * 180f
                    if (score == null) {
                        drawArc(
                            color = levelColor.copy(alpha = 0.6f),
                            startAngle = 180f,
                            sweepAngle = sweep,
                            useCenter = false,
                            topLeft = topLeft,
                            size = arcSize,
                            style = stroke,
                        )
                    } else {
                        val brush = Brush.sweepGradient(
                            0.0f to gradient[2],
                            0.5f to gradient[0],
                            0.75f to gradient[1],
                            1.0f to gradient[2],
                            center = center,
                        )
                        drawArc(
                            brush = brush,
                            startAngle = 180f,
                            sweepAngle = sweep,
                            useCenter = false,
                            topLeft = topLeft,
                            size = arcSize,
                            style = stroke,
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
            }
            if (score != null) {
                Text(
                    text = animatedScore.toDouble().toDecimalLabel(),
                    style = MaterialTheme.typography.displayLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.align(Alignment.TopCenter).offset(y = 86.dp),
                )
                Text(
                    text = riskText,
                    style = MaterialTheme.typography.labelSmall,
                    color = level.onContainerColor(),
                    modifier = Modifier.align(Alignment.TopCenter).offset(y = 142.dp),
                )
            } else {
                Text(
                    text = levelText,
                    style = MaterialTheme.typography.titleMedium,
                    color = level.onContainerColor(),
                    modifier = Modifier.align(Alignment.TopCenter).offset(y = 102.dp),
                )
            }
            Text(
                text = stringResource(R.string.gauge_min),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.align(Alignment.TopStart).offset(x = 34.dp, y = 150.dp),
            )
            Text(
                text = stringResource(R.string.gauge_max),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.align(Alignment.TopEnd).offset(x = (-31).dp, y = 150.dp),
            )
        }
        if (score == null && onRecordPefClick != null) {
            TextButton(onClick = onRecordPefClick, modifier = Modifier.heightIn(min = 48.dp)) {
                Text(
                    text = stringResource(R.string.gauge_record_pef_for_full_score),
                    style = MaterialTheme.typography.labelMedium,
                )
            }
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
                RiskGauge(score = 15.3, level = RiskLevel.RENDAH)
            }
        }
    }
}

@PreviewLightDark
@Composable
private fun RiskGaugeGinaPreview() {
    UdarasaTheme {
        Surface {
            Column(modifier = Modifier.fillMaxWidth().padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                RiskLevel.entries.forEach { level ->
                    RiskGauge(score = null, level = level, onRecordPefClick = {})
                }
            }
        }
    }
}
