package com.udarasa.app.ui.components

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import com.udarasa.app.R
import com.udarasa.app.ui.theme.UdarasaTheme

private const val SHIMMER_MILLIS = 1_100
private val ShimmerLineFractions = listOf(1f, 1f, 0.6f)

/** Keadaan penjelasan AI di Hasil Risiko: belum diminta, sedang dibuat, siap (dari AI atau cache), atau gagal. */
sealed interface AiExplanationState {
    data object Idle : AiExplanationState
    data object Loading : AiExplanationState
    data class Ready(val text: String) : AiExplanationState
    data object Failed : AiExplanationState
}

/**
 * Kartu "Penjelasan sederhana" (Figma "05 Hasil Risiko"): tombol tonal → shimmer 3 baris → 2–3 kalimat AI dengan label
 * "Dibuat AI · bisa keliru" dan tautan "Tanya lebih lanjut". Saat offline tombol nonaktif + "Butuh internet";
 * penjelasan yang sudah tersimpan tetap tampil walau offline.
 */
@Composable
fun AiExplanationCard(
    state: AiExplanationState,
    isOffline: Boolean,
    onExplain: () -> Unit,
    onAskMore: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primaryContainer),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 16.dp)
                .animateContentSize()
                .semantics { liveRegion = LiveRegionMode.Polite },
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Header()
            when (state) {
                AiExplanationState.Idle -> ActionArea(
                    message = null,
                    buttonLabel = stringResource(R.string.result_ai_explain),
                    isOffline = isOffline,
                    onClick = onExplain,
                )
                AiExplanationState.Loading -> ShimmerLines()
                is AiExplanationState.Ready -> ReadyContent(text = state.text, onAskMore = onAskMore)
                AiExplanationState.Failed -> ActionArea(
                    message = stringResource(R.string.result_ai_error),
                    buttonLabel = stringResource(R.string.action_retry),
                    isOffline = isOffline,
                    onClick = onExplain,
                    isRetry = true,
                )
            }
        }
    }
}

@Composable
private fun Header() {
    Row(verticalAlignment = Alignment.CenterVertically) {
        AssistantAvatar(size = 28.dp)
        Spacer(Modifier.width(10.dp))
        Text(
            text = stringResource(R.string.result_ai_title),
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.weight(1f),
        )
        Text(
            text = stringResource(R.string.result_ai_badge),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier
                .background(MaterialTheme.colorScheme.surfaceContainer, CircleShape)
                .padding(horizontal = 8.dp, vertical = 2.dp),
        )
    }
}

@Composable
private fun ActionArea(
    message: String?,
    buttonLabel: String,
    isOffline: Boolean,
    onClick: () -> Unit,
    isRetry: Boolean = false,
) {
    message?.let {
        Text(text = it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
    FilledTonalButton(
        onClick = onClick,
        enabled = !isOffline,
        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
    ) {
        Icon(
            imageVector = if (isRetry) Icons.Rounded.Refresh else Icons.Rounded.AutoAwesome,
            contentDescription = null,
            modifier = Modifier.size(18.dp),
        )
        Spacer(Modifier.width(8.dp))
        Text(buttonLabel)
    }
    if (isOffline) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                Icons.Outlined.CloudOff,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(16.dp),
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = stringResource(R.string.result_ai_needs_internet),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun ReadyContent(text: String, onAskMore: () -> Unit) {
    val formatted = remember(text) { formatChatText(text) }
    Text(text = formatted, style = MaterialTheme.typography.bodyMedium)
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = stringResource(R.string.result_ai_label),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f),
        )
        TextButton(onClick = onAskMore, modifier = Modifier.heightIn(min = 48.dp)) {
            Text(stringResource(R.string.result_ai_ask_more), style = MaterialTheme.typography.titleSmall)
            Icon(
                Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

/** Placeholder memuat: tiga garis dengan kilau bergerak (tanpa library shimmer). */
@Composable
private fun ShimmerLines() {
    val description = stringResource(R.string.result_ai_loading)
    val base = MaterialTheme.colorScheme.surfaceContainer
    val highlight = MaterialTheme.colorScheme.surfaceContainerLowest
    val transition = rememberInfiniteTransition(label = "shimmer")
    val progress by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(SHIMMER_MILLIS, easing = LinearEasing)),
        label = "shimmerProgress",
    )
    Column(
        modifier = Modifier.fillMaxWidth().clearAndSetSemantics { contentDescription = description },
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        ShimmerLineFractions.forEach { fraction ->
            Box(
                modifier = Modifier
                    .fillMaxWidth(fraction)
                    .height(14.dp)
                    .clip(RoundedCornerShape(7.dp))
                    .drawBehind {
                        val start = progress * size.width * 2 - size.width
                        drawRect(
                            Brush.linearGradient(
                                colors = listOf(base, highlight, base),
                                start = Offset(start, 0f),
                                end = Offset(start + size.width, 0f),
                            ),
                        )
                    },
            )
        }
    }
}

@PreviewLightDark
@Composable
private fun AiExplanationCardPreview() {
    UdarasaTheme {
        Surface(color = MaterialTheme.colorScheme.background) {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                AiExplanationCard(AiExplanationState.Idle, isOffline = false, onExplain = {}, onAskMore = {})
                AiExplanationCard(AiExplanationState.Loading, isOffline = false, onExplain = {}, onAskMore = {})
                AiExplanationCard(
                    AiExplanationState.Ready(
                        "Risiko seranganmu hari ini **menengah**. Asmamu belum sepenuhnya terkontrol bulan ini dan " +
                            "udara di sekitarmu cukup berpolusi (PM2.5 45). Ikuti langkah zona kuning di rencana aksimu.",
                    ),
                    isOffline = false,
                    onExplain = {},
                    onAskMore = {},
                )
                AiExplanationCard(AiExplanationState.Failed, isOffline = false, onExplain = {}, onAskMore = {})
                AiExplanationCard(AiExplanationState.Idle, isOffline = true, onExplain = {}, onAskMore = {})
            }
        }
    }
}
