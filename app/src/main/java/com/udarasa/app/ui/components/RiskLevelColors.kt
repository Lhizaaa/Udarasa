package com.udarasa.app.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import com.udarasa.app.domain.model.RiskLevel
import com.udarasa.app.ui.theme.UdarasaTheme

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
