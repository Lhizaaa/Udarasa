package com.udarasa.app.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import com.udarasa.app.R
import com.udarasa.app.ui.theme.UdarasaTheme

/**
 * Dialog "Sumber data" (layar Polusi, nanti juga Profil › Tentang): atribusi CAMS via Open-Meteo.com dengan tautan
 * Open-Meteo.com & CC BY 4.0 (syarat lisensi), keterangan "data diolah", dan catatan model. Atribusi dipindah ke sini
 * agar layar utama tetap sederhana (docs/SIMPLE_UX.md) tanpa membuat lisensi sulit ditemukan.
 */
@Composable
fun DataSourceDialog(onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Outlined.Info, contentDescription = null) },
        title = { Text(stringResource(R.string.air_quality_data_source)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = linkedStringResource(R.string.air_quality_attribution),
                    style = MaterialTheme.typography.bodyMedium,
                )
                Text(
                    text = stringResource(R.string.air_quality_model_note),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_close)) } },
    )
}

@PreviewLightDark
@Composable
private fun DataSourceDialogPreview() {
    UdarasaTheme {
        DataSourceDialog(onDismiss = {})
    }
}
