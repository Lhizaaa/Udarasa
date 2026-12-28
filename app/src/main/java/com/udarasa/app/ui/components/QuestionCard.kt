package com.udarasa.app.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.error
import androidx.compose.ui.semantics.semantics
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import com.udarasa.app.R
import com.udarasa.app.ui.theme.UdarasaTheme

/**
 * Kartu pertanyaan ya/tidak GINA. Seluruh kartu dapat diketuk (target sentuh besar) dan berganti latar saat "Ya",
 * sehingga jawaban terlihat tanpa harus membaca posisi switch.
 *
 * Kartu pertanyaan ya/tidak.
 */
@Composable
fun QuestionCard(
    text: String,
    supportingText: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val container by animateColorAsState(
        if (checked) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
        label = "questionContainer",
    )
    Card(
        modifier = modifier.toggleable(value = checked, role = Role.Switch, onValueChange = onCheckedChange),
        colors = CardDefaults.cardColors(containerColor = container),
        elevation = CardDefaults.cardElevation(defaultElevation = if (checked) 0.dp else 2.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(text = text, style = MaterialTheme.typography.titleMedium)
                Text(
                    text = supportingText,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(Modifier.width(12.dp))
            Switch(checked = checked, onCheckedChange = null)
        }
    }
}

/**
 * Kolom isian: kotak `surface` bergaris `outline` (fokus/eror 2 dp) dengan
 * label kecil di dalam kotak dan teks bantuan di bawahnya. Dipakai bersama layar formulir (onboarding, obat, profil)
 * agar gaya isian seragam.
 *
 * Kolom isian bergaya seragam.
 */
@Composable
fun UdarasaTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    supportingText: String? = null,
    isError: Boolean = false,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    enabled: Boolean = true,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val focused by interactionSource.collectIsFocusedAsState()
    val shape = MaterialTheme.shapes.small
    val colors = MaterialTheme.colorScheme
    val borderColor = when {
        !enabled -> colors.outlineVariant
        isError -> colors.error
        focused -> colors.primary
        else -> colors.outline
    }
    Column(modifier = modifier) {
        TextField(
            value = value,
            onValueChange = onValueChange,
            label = { Text(label) },
            isError = isError,
            enabled = enabled,
            singleLine = true,
            keyboardOptions = keyboardOptions,
            keyboardActions = keyboardActions,
            interactionSource = interactionSource,
            shape = shape,
            colors = TextFieldDefaults.colors(
                focusedContainerColor = colors.surface,
                unfocusedContainerColor = colors.surface,
                errorContainerColor = colors.surface,
                disabledContainerColor = colors.surface,
                focusedIndicatorColor = Color.Transparent,
                unfocusedIndicatorColor = Color.Transparent,
                errorIndicatorColor = Color.Transparent,
                disabledIndicatorColor = Color.Transparent,
                focusedLabelColor = colors.primary,
                unfocusedLabelColor = if (value.isEmpty()) colors.onSurfaceVariant else colors.primary,
                disabledLabelColor = colors.onSurfaceVariant.copy(alpha = 0.6f),
                disabledTextColor = colors.onSurfaceVariant.copy(alpha = 0.6f),
            ),
            modifier = Modifier
                .fillMaxWidth()
                .border(width = if (focused || isError) 2.dp else 1.dp, color = borderColor, shape = shape)
                .semantics { if (isError && supportingText != null) error(supportingText) },
        )
        supportingText?.let {
            Text(
                text = it,
                style = MaterialTheme.typography.labelMedium,
                color = if (isError) colors.error else colors.onSurfaceVariant,
                modifier = Modifier.padding(top = 6.dp),
            )
        }
    }
}

@PreviewLightDark
@Composable
private fun QuestionCardPreview() {
    UdarasaTheme {
        Column(
            modifier = Modifier.background(MaterialTheme.colorScheme.background).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            QuestionCard(stringResource(R.string.gina_daytime_symptoms), stringResource(R.string.symptom_question_supporting), true, {})
            QuestionCard(stringResource(R.string.gina_night_waking), stringResource(R.string.symptom_question_supporting), false, {})
        }
    }
}

@PreviewLightDark
@Composable
private fun UdarasaTextFieldPreview() {
    UdarasaTheme {
        Column(
            modifier = Modifier.background(MaterialTheme.colorScheme.background).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            UdarasaTextField(value = "Raka", onValueChange = {}, label = stringResource(R.string.onboarding_name_label))
            UdarasaTextField(
                value = "",
                onValueChange = {},
                label = stringResource(R.string.onboarding_pef_label),
                supportingText = stringResource(R.string.onboarding_pef_hint),
            )
        }
    }
}
