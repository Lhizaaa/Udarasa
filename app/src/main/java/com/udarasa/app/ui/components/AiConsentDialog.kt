package com.udarasa.app.ui.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.PrivacyTip
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.window.DialogProperties
import com.udarasa.app.R
import com.udarasa.app.ui.theme.UdarasaTheme

/**
 * Dialog persetujuan data asisten AI, dipakai bersama layar Asisten dan Hasil Cek. Menjelaskan data apa yang dikirim
 * (tanpa nama/lokasi) sebelum `aiConsentGiven` disimpan; "Tidak sekarang" berarti tidak ada data yang dikirim.
 *
 * Dialog izin kirim data ke AI.
 */
@Composable
fun AiConsentDialog(onAgree: () -> Unit, onDecline: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDecline,
        properties = DialogProperties(dismissOnClickOutside = false),
        icon = { Icon(Icons.Outlined.PrivacyTip, contentDescription = null) },
        title = { Text(stringResource(R.string.assistant_consent_title)) },
        text = { Text(stringResource(R.string.assistant_consent_body)) },
        confirmButton = { TextButton(onClick = onAgree) { Text(stringResource(R.string.assistant_consent_agree)) } },
        dismissButton = { TextButton(onClick = onDecline) { Text(stringResource(R.string.assistant_consent_decline)) } },
    )
}

@PreviewLightDark
@Composable
private fun AiConsentDialogPreview() {
    UdarasaTheme {
        AiConsentDialog(onAgree = {}, onDecline = {})
    }
}
