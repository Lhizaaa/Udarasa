package com.udarasa.app.ui.assistant

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Science
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.udarasa.app.R
import com.udarasa.app.domain.assistant.AssistantPrompts
import com.udarasa.app.domain.evaluator.FuzzyExacerbationRiskEvaluator
import com.udarasa.app.domain.fuzzy.AsthmaFuzzyKnowledgeBase
import com.udarasa.app.domain.model.ChatMessage
import com.udarasa.app.domain.model.ChatRole
import com.udarasa.app.domain.model.RiskAssessment
import com.udarasa.app.domain.model.RiskInput
import com.udarasa.app.domain.model.RiskLevel
import com.udarasa.app.ui.LocalShowCalculationDetails
import com.udarasa.app.ui.components.AiConsentDialog
import com.udarasa.app.ui.components.AssistantAvatar
import com.udarasa.app.ui.components.ChatBubble
import com.udarasa.app.ui.components.TypingIndicator
import com.udarasa.app.ui.components.color
import com.udarasa.app.ui.components.containerColor
import com.udarasa.app.ui.components.onContainerColor
import com.udarasa.app.ui.simple.simpleLabelRes
import com.udarasa.app.ui.simple.statusLabelRes
import com.udarasa.app.ui.theme.UdarasaTheme
import java.util.Locale
import kotlin.math.roundToInt

private const val TYPING_ITEM_KEY = "typing"
private val ContentMaxWidth = 720.dp
private val IndonesianLocale: Locale = Locale.forLanguageTag("id-ID")

@Composable
fun AssistantScreen(
    viewModel: AssistantViewModel,
    onDeclineConsent: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    AssistantContent(
        uiState = uiState,
        onInputChange = viewModel::onInputChange,
        onSend = viewModel::send,
        onSuggestionClick = viewModel::onSuggestionClick,
        onGiveConsent = viewModel::giveConsent,
        onDeclineConsent = onDeclineConsent,
        onClearHistory = viewModel::clearHistory,
        modifier = modifier,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AssistantContent(
    uiState: AssistantUiState,
    onInputChange: (String) -> Unit,
    onSend: () -> Unit,
    onSuggestionClick: (String) -> Unit,
    onGiveConsent: () -> Unit,
    onDeclineConsent: () -> Unit,
    onClearHistory: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var showClearDialog by rememberSaveable { mutableStateOf(false) }
    val listState = rememberLazyListState()
    val newestMessageId = uiState.messages.lastOrNull()?.id
    LaunchedEffect(newestMessageId, uiState.isSending) {
        if (newestMessageId != null || uiState.isSending) listState.animateScrollToItem(0)
    }

    Surface(modifier = modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Box(modifier = Modifier.fillMaxSize().imePadding(), contentAlignment = Alignment.TopCenter) {
            Column(modifier = Modifier.widthIn(max = ContentMaxWidth).fillMaxSize()) {
                AssistantTopBar(
                    canClear = uiState.messages.isNotEmpty(),
                    onClearClick = { showClearDialog = true },
                )
                Column(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    InfoBanner(
                        icon = Icons.Outlined.Info,
                        text = stringResource(R.string.assistant_disclaimer),
                        containerColor = MaterialTheme.colorScheme.surfaceContainer,
                        contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (uiState.isDemoMode) {
                        InfoBanner(
                            icon = Icons.Outlined.Science,
                            text = stringResource(R.string.assistant_demo_banner),
                            containerColor = MaterialTheme.colorScheme.secondaryContainer,
                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                        )
                    }
                    if (uiState.isOffline) {
                        InfoBanner(
                            icon = Icons.Outlined.CloudOff,
                            text = stringResource(R.string.assistant_offline_banner),
                            containerColor = UdarasaTheme.colors.zoneYellowContainer,
                            contentColor = UdarasaTheme.colors.onZoneYellowContainer,
                        )
                    }
                    uiState.contextAssessment?.let { ContextPill(assessment = it) }
                }
                Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    if (uiState.messages.isEmpty() && !uiState.isSending) {
                        EmptyConversation(modifier = Modifier.align(Alignment.Center).padding(24.dp))
                    }
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        state = listState,
                        reverseLayout = true,
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        if (uiState.isSending) {
                            item(key = TYPING_ITEM_KEY) { TypingIndicator(modifier = Modifier.animateItem()) }
                        }
                        items(uiState.messages.asReversed(), key = { it.id }) { message ->
                            ChatBubble(message = message, modifier = Modifier.animateItem())
                        }
                    }
                }
                SuggestionChips(
                    level = uiState.contextAssessment?.riskLevel,
                    messages = uiState.messages,
                    enabled = uiState.canSend,
                    onSuggestionClick = onSuggestionClick,
                )
                uiState.errorMessage?.let { error ->
                    Text(
                        text = stringResource(error),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.padding(horizontal = 24.dp),
                    )
                }
                MessageInput(
                    value = uiState.input,
                    enabled = !uiState.isOffline && !uiState.isSending,
                    canSend = uiState.canSend && uiState.input.isNotBlank(),
                    onValueChange = onInputChange,
                    onSend = onSend,
                )
            }
        }
    }

    if (uiState.needsConsent) {
        AiConsentDialog(onAgree = onGiveConsent, onDecline = onDeclineConsent)
    }
    if (showClearDialog) {
        AlertDialog(
            onDismissRequest = { showClearDialog = false },
            icon = { Icon(Icons.Outlined.DeleteOutline, contentDescription = null) },
            title = { Text(stringResource(R.string.assistant_clear_dialog_title)) },
            text = { Text(stringResource(R.string.assistant_clear_dialog_body)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        onClearHistory()
                        showClearDialog = false
                    },
                ) { Text(stringResource(R.string.action_delete)) }
            },
            dismissButton = {
                TextButton(onClick = { showClearDialog = false }) { Text(stringResource(R.string.action_cancel)) }
            },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AssistantTopBar(canClear: Boolean, onClearClick: () -> Unit) {
    TopAppBar(
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                AssistantAvatar(size = 40.dp, icon = Icons.Outlined.ChatBubbleOutline)
                Spacer(Modifier.width(12.dp))
                Column {
                    Text(
                        text = stringResource(R.string.assistant_title),
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = stringResource(R.string.assistant_subtitle),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        },
        actions = {
            IconButton(
                onClick = onClearClick,
                enabled = canClear,
                colors = IconButtonDefaults.iconButtonColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    disabledContainerColor = MaterialTheme.colorScheme.surface,
                ),
            ) {
                Icon(Icons.Outlined.DeleteOutline, contentDescription = stringResource(R.string.assistant_clear_history))
            }
        },
        colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
    )
}

@Composable
private fun InfoBanner(
    icon: ImageVector,
    text: String,
    containerColor: Color,
    contentColor: Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = containerColor,
        contentColor = contentColor,
    ) {
        Row(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp), verticalAlignment = Alignment.Top) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(10.dp))
            Text(text = text, style = MaterialTheme.typography.bodySmall)
        }
    }
}

/**
 * Baris konteks (Figma S11): titik warna level + "Hasil cek terakhir: {status}". Tiupan napas dan angka PM2.5
 * hanya saat Detail perhitungan menyala.
 */
@Composable
private fun ContextPill(assessment: RiskAssessment, modifier: Modifier = Modifier) {
    val level = assessment.riskLevel
    val showDetails = LocalShowCalculationDetails.current
    val parts = buildList {
        add(stringResource(R.string.assistant_context_risk, stringResource(level.statusLabelRes())))
        if (showDetails) {
            assessment.actionZone?.let { add(stringResource(it.simpleLabelRes())) }
            assessment.pm25?.let { add(stringResource(R.string.assistant_context_pm25, it.roundToInt())) }
        }
    }
    Row(
        modifier = modifier
            .background(level.containerColor(), CircleShape)
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(modifier = Modifier.size(8.dp).background(level.color(), CircleShape))
        Spacer(Modifier.width(8.dp))
        Text(
            text = stringResource(R.string.assistant_context, parts.joinToString(" · ")),
            style = MaterialTheme.typography.labelMedium,
            color = level.onContainerColor(),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun EmptyConversation(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        AssistantAvatar(size = 56.dp)
        Text(
            text = stringResource(R.string.assistant_empty_title),
            style = MaterialTheme.typography.titleMedium,
            textAlign = TextAlign.Center,
        )
        Text(
            text = stringResource(R.string.assistant_empty_body),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}

/**
 * Chip saran (docs/SIMPLE_UX.md): "Kenapa hasil saya {status}?" (hanya bila ada hasil cek), beda obat, dan kapan ke IGD.
 * Seperti Figma S11, chip tetap tampil di atas kolom input setelah percakapan dimulai; chip yang sudah ditanyakan disembunyikan.
 */
@Composable
private fun SuggestionChips(
    level: RiskLevel?,
    messages: List<ChatMessage>,
    enabled: Boolean,
    onSuggestionClick: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val suggestions = remainingSuggestions(
        suggestions = listOfNotNull(
            level?.let {
                stringResource(R.string.assistant_suggestion_why_risk, stringResource(it.statusLabelRes()).lowercase(IndonesianLocale))
            },
            stringResource(R.string.assistant_suggestion_medication),
            stringResource(R.string.assistant_suggestion_emergency),
        ),
        messages = messages,
    )
    if (suggestions.isEmpty()) return
    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        suggestions.forEach { suggestion ->
            AssistChip(
                onClick = { onSuggestionClick(suggestion) },
                label = { Text(suggestion) },
                enabled = enabled,
                shape = CircleShape,
                colors = AssistChipDefaults.assistChipColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier.heightIn(min = 48.dp),
            )
        }
    }
}

@Composable
private fun MessageInput(
    value: String,
    enabled: Boolean,
    canSend: Boolean,
    onValueChange: (String) -> Unit,
    onSend: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            enabled = enabled,
            placeholder = { Text(stringResource(R.string.assistant_input_placeholder)) },
            shape = RoundedCornerShape(28.dp),
            maxLines = 4,
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.Sentences,
                imeAction = ImeAction.Send,
            ),
            keyboardActions = KeyboardActions(onSend = { if (canSend) onSend() }),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = MaterialTheme.colorScheme.surface,
                unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                disabledContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
            ),
            modifier = Modifier.weight(1f),
        )
        Spacer(Modifier.width(8.dp))
        FilledIconButton(
            onClick = onSend,
            enabled = canSend,
            shape = CircleShape,
            modifier = Modifier.size(48.dp),
        ) {
            Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = stringResource(R.string.assistant_send))
        }
    }
}

/** Saran yang belum pernah dikirim pengguna (dibandingkan tanpa beda huruf besar/kecil dan spasi tepi). */
internal fun remainingSuggestions(suggestions: List<String>, messages: List<ChatMessage>): List<String> {
    val asked = messages.filter { it.role == ChatRole.USER }.map { it.text.trim().lowercase(IndonesianLocale) }.toSet()
    return suggestions.filterNot { it.trim().lowercase(IndonesianLocale) in asked }
}

private val previewAssessment: RiskAssessment =
    FuzzyExacerbationRiskEvaluator(AsthmaFuzzyKnowledgeBase.createEngine()).evaluate(RiskInput(1, 75.0, 45.0))

private val previewMessages = listOf(
    ChatMessage(1, ChatRole.USER, "Jelaskan hasil cek saya dengan bahasa sederhana", 0L, null),
    ChatMessage(
        2,
        ChatRole.ASSISTANT,
        "Kondisi Anda hari ini perlu **hati-hati**. Gejala belum sepenuhnya terkendali dan polusi sedang. " +
            "Pakai obat pencegah, bawa obat darurat, dan kurangi kegiatan di luar.",
        0L,
        null,
    ),
    ChatMessage(3, ChatRole.USER, "Sesak berat, obat semprot tidak membantu", 0L, null),
    ChatMessage(4, ChatRole.ASSISTANT, AssistantPrompts.EMERGENCY_REPLY, 0L, null, isSafetyNotice = true),
    ChatMessage(5, ChatRole.USER, "Apa beda obat pencegah dan obat darurat?", 0L, null),
)

@Composable
private fun AssistantPreviewContent(uiState: AssistantUiState) {
    UdarasaTheme {
        AssistantContent(
            uiState = uiState,
            onInputChange = {},
            onSend = {},
            onSuggestionClick = {},
            onGiveConsent = {},
            onDeclineConsent = {},
            onClearHistory = {},
        )
    }
}

@PreviewLightDark
@Composable
private fun AssistantContentEmptyPreview() {
    AssistantPreviewContent(AssistantUiState(contextAssessment = previewAssessment))
}

@PreviewLightDark
@Composable
private fun AssistantContentFilledPreview() {
    AssistantPreviewContent(
        AssistantUiState(
            messages = previewMessages,
            isSending = true,
            contextAssessment = previewAssessment,
        ),
    )
}

@Preview(name = "Detail perhitungan menyala")
@Composable
private fun AssistantContentDetailsPreview() {
    CompositionLocalProvider(LocalShowCalculationDetails provides true) {
        AssistantPreviewContent(AssistantUiState(messages = previewMessages.take(2), contextAssessment = previewAssessment))
    }
}

@Preview(name = "Offline + mode demo")
@Composable
private fun AssistantContentOfflineDemoPreview() {
    AssistantPreviewContent(
        AssistantUiState(
            messages = previewMessages.take(2),
            input = "Apa beda obat pencegah dan obat darurat?",
            isDemoMode = true,
            isOffline = true,
        ),
    )
}
