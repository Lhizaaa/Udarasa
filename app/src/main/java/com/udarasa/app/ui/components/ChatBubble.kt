package com.udarasa.app.ui.components

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.StartOffset
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.udarasa.app.R
import com.udarasa.app.domain.model.ChatMessage
import com.udarasa.app.domain.model.ChatRole
import com.udarasa.app.ui.theme.UdarasaTheme

private const val BUBBLE_MAX_WIDTH_FRACTION = 0.8f
private const val TYPING_DOT_COUNT = 3
private const val TYPING_PULSE_MILLIS = 450
private const val TYPING_DOT_OFFSET_MILLIS = 150

private val UserBubbleShape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp, bottomEnd = 6.dp, bottomStart = 20.dp)
private val AssistantBubbleShape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp, bottomEnd = 20.dp, bottomStart = 6.dp)

private val EMPHASIS_REGEX = Regex("""\*\*(.+?)\*\*|(?<![*\w])\*(?!\s)(.+?)(?<!\s)\*(?![*\w])""")
private val BULLET_REGEX = Regex("""^(\s*)[*\-]\s+""")
private val HEADING_REGEX = Regex("""^#{1,6}\s+""")

/**
 * Gelembung chat: pengguna di kanan (`primaryContainer`), asisten di kiri (`surface` + avatar ✨), dan varian
 * peringatan keselamatan (`zoneRedContainer` + ikon peringatan) untuk balasan darurat tanpa AI. Lebar maks. 80%.
 *
 * Gelembung chat.
 */
@Composable
fun ChatBubble(message: ChatMessage, modifier: Modifier = Modifier) {
    when {
        message.role == ChatRole.USER -> UserBubble(message.text, modifier)
        message.isSafetyNotice -> SafetyNoticeBubble(message.text, modifier)
        else -> AssistantBubble(message.text, modifier)
    }
}

/**
 * Avatar bulat asisten di atas `primaryContainer`: ikon `AutoAwesome` 28dp di gelembung; header memakai
 * `ChatBubbleOutline` 40dp (sama dengan ikon tab Asisten).
 *
 * Ikon bulat asisten.
 */
@Composable
fun AssistantAvatar(modifier: Modifier = Modifier, size: Dp = 28.dp, icon: ImageVector = Icons.Rounded.AutoAwesome) {
    Box(
        modifier = modifier.size(size).background(MaterialTheme.colorScheme.primaryContainer, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onPrimaryContainer,
            modifier = Modifier.size(size * 0.55f),
        )
    }
}

/**
 * Indikator "sedang mengetik": avatar + tiga titik yang berdenyut bergantian.
 *
 * Animasi asisten mengetik.
 */
@Composable
fun TypingIndicator(modifier: Modifier = Modifier) {
    val description = stringResource(R.string.assistant_typing)
    val transition = rememberInfiniteTransition(label = "typing")
    Row(
        modifier = modifier.fillMaxWidth().clearAndSetSemantics { contentDescription = description },
        verticalAlignment = Alignment.Bottom,
    ) {
        AssistantAvatar()
        Spacer(Modifier.width(8.dp))
        Surface(shape = AssistantBubbleShape, color = MaterialTheme.colorScheme.surface, shadowElevation = 1.dp) {
            Row(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                repeat(TYPING_DOT_COUNT) { index ->
                    val alpha by transition.animateFloat(
                        initialValue = 0.25f,
                        targetValue = 1f,
                        animationSpec = infiniteRepeatable(
                            animation = tween(TYPING_PULSE_MILLIS),
                            repeatMode = RepeatMode.Reverse,
                            initialStartOffset = StartOffset(index * TYPING_DOT_OFFSET_MILLIS),
                        ),
                        label = "typingDot$index",
                    )
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .graphicsLayer { this.alpha = alpha }
                            .background(MaterialTheme.colorScheme.onSurfaceVariant, CircleShape),
                    )
                }
            }
        }
    }
}

@Composable
private fun UserBubble(text: String, modifier: Modifier = Modifier) {
    val description = stringResource(R.string.assistant_bubble_user, text)
    Box(modifier = modifier.fillMaxWidth(), contentAlignment = Alignment.CenterEnd) {
        Box(modifier = Modifier.fillMaxWidth(BUBBLE_MAX_WIDTH_FRACTION), contentAlignment = Alignment.CenterEnd) {
            Surface(
                shape = UserBubbleShape,
                color = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.clearAndSetSemantics { contentDescription = description },
            ) {
                Text(
                    text = text,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                )
            }
        }
    }
}

@Composable
private fun AssistantBubble(text: String, modifier: Modifier = Modifier) {
    val description = stringResource(R.string.assistant_bubble_assistant, text)
    val formatted = remember(text) { formatChatText(text) }
    Row(modifier = modifier.fillMaxWidth(), verticalAlignment = Alignment.Bottom) {
        AssistantAvatar()
        Spacer(Modifier.width(8.dp))
        Box(modifier = Modifier.fillMaxWidth(BUBBLE_MAX_WIDTH_FRACTION)) {
            Surface(
                shape = AssistantBubbleShape,
                color = MaterialTheme.colorScheme.surface,
                contentColor = MaterialTheme.colorScheme.onSurface,
                shadowElevation = 1.dp,
                modifier = Modifier.clearAndSetSemantics { contentDescription = description },
            ) {
                Text(
                    text = formatted,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                )
            }
        }
    }
}

@Composable
private fun SafetyNoticeBubble(text: String, modifier: Modifier = Modifier) {
    val label = stringResource(R.string.assistant_safety_label)
    val description = "$label. $text"
    Row(modifier = modifier.fillMaxWidth(), verticalAlignment = Alignment.Bottom) {
        Box(
            modifier = Modifier.size(28.dp).background(UdarasaTheme.colors.zoneRed, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Rounded.WarningAmber,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.surface,
                modifier = Modifier.size(16.dp),
            )
        }
        Spacer(Modifier.width(8.dp))
        Box(modifier = Modifier.fillMaxWidth(BUBBLE_MAX_WIDTH_FRACTION)) {
            Surface(
                shape = AssistantBubbleShape,
                color = UdarasaTheme.colors.zoneRedContainer,
                contentColor = UdarasaTheme.colors.onZoneRedContainer,
                modifier = Modifier.clearAndSetSemantics { contentDescription = description },
            ) {
                Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                    Text(text = label, style = MaterialTheme.typography.titleSmall)
                    Spacer(Modifier.size(4.dp))
                    Text(text = text, style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
    }
}

/** Merapikan markdown ringan dari model: `**tebal**` → tebal, `*miring*` → miring, butir `*`/`-` → `•`, tanda judul `#` dibuang. */
internal fun formatChatText(text: String): AnnotatedString = buildAnnotatedString {
    text.trim().lines().forEachIndexed { index, rawLine ->
        if (index > 0) append('\n')
        val line = HEADING_REGEX.replace(rawLine, "").let { line ->
            BULLET_REGEX.replace(line) { match -> "${match.groupValues[1]}• " }
        }
        var cursor = 0
        EMPHASIS_REGEX.findAll(line).forEach { match ->
            append(line.substring(cursor, match.range.first))
            val bold = match.groupValues[1]
            val style = if (bold.isNotEmpty()) {
                SpanStyle(fontWeight = FontWeight.SemiBold)
            } else {
                SpanStyle(fontStyle = FontStyle.Italic)
            }
            withStyle(style) { append(bold.ifEmpty { match.groupValues[2] }) }
            cursor = match.range.last + 1
        }
        append(line.substring(cursor))
    }
}

@PreviewLightDark
@Composable
private fun ChatBubblePreview() {
    UdarasaTheme {
        Surface(color = MaterialTheme.colorScheme.background) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                ChatBubble(ChatMessage(1, ChatRole.USER, "Kenapa hasil saya hati-hati?", 0L, null))
                ChatBubble(
                    ChatMessage(
                        2,
                        ChatRole.ASSISTANT,
                        "Hasil Anda **hati-hati** karena:\n* gejala belum sepenuhnya terkendali\n* tiupan napas menurun",
                        0L,
                        null,
                    ),
                )
                ChatBubble(
                    ChatMessage(
                        3,
                        ChatRole.ASSISTANT,
                        "Pakai obat darurat sesuai rencana aksi. Bila tidak membaik, segera hubungi 119 atau ke IGD terdekat.",
                        0L,
                        null,
                        isSafetyNotice = true,
                    ),
                )
                TypingIndicator()
            }
        }
    }
}
