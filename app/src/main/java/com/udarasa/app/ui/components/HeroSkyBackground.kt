package com.udarasa.app.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.udarasa.app.domain.model.AqiCategory
import com.udarasa.app.ui.theme.UdarasaTheme

/** Warna langit hero: baik → biru muda, sedang & sensitif → kuning pucat, ≥ tidak sehat → jingga pucat. */
@Composable
fun AqiCategory?.skyColor(): Color = when (this) {
    null, AqiCategory.BAIK -> UdarasaTheme.colors.skyBaik
    AqiCategory.SEDANG, AqiCategory.TIDAK_SEHAT_SENSITIF -> UdarasaTheme.colors.skySedang
    AqiCategory.TIDAK_SEHAT, AqiCategory.SANGAT_TIDAK_SEHAT, AqiCategory.BERBAHAYA -> UdarasaTheme.colors.skyBuruk
}

/**
 * Latar atas layar yang warnanya mengikuti kategori udara, berganti perlahan seperti langit yang
 * "bernapas".
 *
 * Latar atas yang warnanya mengikuti kualitas udara.
 */
@Composable
fun HeroSkyBackground(
    category: AqiCategory?,
    modifier: Modifier = Modifier,
    height: Dp = 300.dp,
) {
    val color by animateColorAsState(category.skyColor(), label = "heroSky")
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .background(color, RoundedCornerShape(bottomStart = 32.dp, bottomEnd = 32.dp)),
    )
}

@PreviewLightDark
@Composable
private fun HeroSkyBackgroundPreview() {
    UdarasaTheme {
        Column(
            modifier = Modifier.background(MaterialTheme.colorScheme.background),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            HeroSkyBackground(AqiCategory.BAIK, height = 80.dp)
            HeroSkyBackground(AqiCategory.TIDAK_SEHAT_SENSITIF, height = 80.dp)
            HeroSkyBackground(AqiCategory.TIDAK_SEHAT, height = 80.dp)
        }
    }
}
