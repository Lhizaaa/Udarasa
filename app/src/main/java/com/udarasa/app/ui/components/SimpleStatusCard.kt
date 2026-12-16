package com.udarasa.app.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.CheckCircleOutline
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import com.udarasa.app.R
import com.udarasa.app.domain.model.RiskLevel
import com.udarasa.app.ui.simple.statusLabelRes
import com.udarasa.app.ui.simple.statusSentenceRes
import com.udarasa.app.ui.theme.StatusTextStyle
import com.udarasa.app.ui.theme.UdarasaTheme
import java.util.Locale

private val IndonesianLocale: Locale = Locale.forLanguageTag("id-ID")

private fun RiskLevel.icon(): ImageVector = when (this) {
    RiskLevel.RENDAH -> Icons.Rounded.CheckCircleOutline
    RiskLevel.MENENGAH -> Icons.Rounded.WarningAmber
    RiskLevel.TINGGI -> Icons.Rounded.ErrorOutline
}

/**
 * Kartu status besar (docs/SIMPLE_UX.md, Figma S03/S05): ikon dalam lingkaran warna level, overline, kata status
 * (Aman/Hati-hati/Waspada) dan satu kalimat, tanpa angka. Dipakai di Beranda dan Hasil Cek; [content] menampung
 * tambahan (mis. gauge saat Detail perhitungan menyala). [actionLabel] menampilkan baris "… ›" bila kartu bisa diketuk.
 */
@Composable
fun SimpleStatusCard(
    level: RiskLevel,
    overline: String,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    actionLabel: String? = null,
    content: @Composable ColumnScope.() -> Unit = {},
) {
    val containerColor by animateColorAsState(level.containerColor(), label = "statusContainer")
    val circleColor by animateColorAsState(level.color(), label = "statusCircle")
    val textColor = level.onContainerColor()
    val body: @Composable ColumnScope.() -> Unit = {
        Column(
            modifier = Modifier.fillMaxWidth().padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier.size(48.dp).background(circleColor, CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(level.icon(), contentDescription = null, tint = iconTint(level), modifier = Modifier.size(26.dp))
                }
                Spacer(Modifier.width(14.dp))
                Column(modifier = Modifier.semantics(mergeDescendants = true) { heading() }) {
                    Text(
                        text = overline.uppercase(IndonesianLocale),
                        style = MaterialTheme.typography.labelSmall,
                        color = textColor,
                    )
                    Text(
                        text = stringResource(level.statusLabelRes()),
                        style = StatusTextStyle,
                        color = textColor,
                    )
                }
            }
            Text(
                text = stringResource(level.statusSentenceRes()),
                style = MaterialTheme.typography.bodyLarge,
                color = textColor,
            )
            content()
            if (actionLabel != null) {
                Row(modifier = Modifier.heightIn(min = 24.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(text = actionLabel, style = MaterialTheme.typography.titleSmall, color = textColor)
                    Icon(
                        Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = null,
                        tint = textColor,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }
    }
    val colors = CardDefaults.cardColors(containerColor = containerColor, contentColor = textColor)
    if (onClick != null) {
        Card(
            onClick = onClick,
            modifier = modifier.fillMaxWidth().heightIn(min = 48.dp),
            shape = MaterialTheme.shapes.large,
            colors = colors,
            content = body,
        )
    } else {
        Card(modifier = modifier.fillMaxWidth(), shape = MaterialTheme.shapes.large, colors = colors, content = body)
    }
}

/**
 * Ikon di atas lingkaran warna level memakai warna paling gelap dari pasangan kontainer/on-kontainer tema:
 * tema terang → on-kontainer (gelap), tema gelap → kontainer (gelap), agar kontras tetap cukup di kedua tema.
 */
@Composable
private fun iconTint(level: RiskLevel): Color {
    val onContainer = level.onContainerColor()
    val container = level.containerColor()
    return if (onContainer.luminance() < container.luminance()) onContainer else container
}

@PreviewLightDark
@Composable
private fun SimpleStatusCardPreview() {
    UdarasaTheme {
        Surface(color = MaterialTheme.colorScheme.background) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                RiskLevel.entries.forEach { level ->
                    SimpleStatusCard(
                        level = level,
                        overline = stringResource(R.string.status_overline_today),
                        onClick = {},
                        actionLabel = stringResource(R.string.status_see_steps),
                    )
                }
            }
        }
    }
}
