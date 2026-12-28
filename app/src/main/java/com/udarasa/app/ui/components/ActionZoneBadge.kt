package com.udarasa.app.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import com.udarasa.app.R
import com.udarasa.app.domain.evaluator.DecisionTreeRiskEvaluator
import com.udarasa.app.domain.model.ActionZone
import com.udarasa.app.ui.simple.simpleLabelRes
import com.udarasa.app.ui.theme.UdarasaTheme

@Composable
private fun ActionZone.colors(): Triple<Color, Color, Color> = when (this) {
    ActionZone.HIJAU -> Triple(
        UdarasaTheme.colors.zoneGreen,
        UdarasaTheme.colors.zoneGreenContainer,
        UdarasaTheme.colors.onZoneGreenContainer,
    )
    ActionZone.KUNING -> Triple(
        UdarasaTheme.colors.zoneYellow,
        UdarasaTheme.colors.zoneYellowContainer,
        UdarasaTheme.colors.onZoneYellowContainer,
    )
    ActionZone.MERAH -> Triple(
        UdarasaTheme.colors.zoneRed,
        UdarasaTheme.colors.zoneRedContainer,
        UdarasaTheme.colors.onZoneRedContainer,
    )
}

/**
 * Pill zona rencana aksi PEF: titik warna + teks, warna beranimasi saat zona berubah.
 *
 * Label zona tiupan napas.
 */
@Composable
fun ActionZoneBadge(zone: ActionZone, modifier: Modifier = Modifier) {
    val (dot, container, content) = zone.colors()
    val dotColor by animateColorAsState(dot, label = "zoneDot")
    val containerColor by animateColorAsState(container, label = "zoneContainer")
    val contentColor by animateColorAsState(content, label = "zoneContent")
    Row(
        modifier = modifier
            .background(containerColor, CircleShape)
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(modifier = Modifier.size(8.dp).background(dotColor, CircleShape))
        Spacer(modifier = Modifier.width(6.dp))
        Text(text = stringResource(zone.simpleLabelRes()), style = MaterialTheme.typography.labelMedium, color = contentColor)
    }
}

/**
 * Pill netral berisi nama metode penilaian (mis. "Pohon Keputusan").
 *
 * Label nama metode.
 */
@Composable
fun MethodChip(method: String, modifier: Modifier = Modifier) {
    Text(
        text = method,
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier
            .background(MaterialTheme.colorScheme.surfaceContainer, CircleShape)
            .padding(horizontal = 12.dp, vertical = 6.dp),
    )
}

@PreviewLightDark
@Composable
private fun ActionZoneBadgePreview() {
    UdarasaTheme {
        Surface {
            Row(modifier = Modifier.padding(16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ActionZoneBadge(ActionZone.HIJAU)
                ActionZoneBadge(ActionZone.KUNING)
                ActionZoneBadge(ActionZone.MERAH)
                MethodChip(DecisionTreeRiskEvaluator().methodName)
            }
        }
    }
}
