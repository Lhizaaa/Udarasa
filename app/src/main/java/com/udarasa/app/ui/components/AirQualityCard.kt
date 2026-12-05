package com.udarasa.app.ui.components

import androidx.annotation.StringRes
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Air
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.fromHtml
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.udarasa.app.R
import com.udarasa.app.domain.model.AirQuality
import com.udarasa.app.domain.model.AqiCategory
import com.udarasa.app.ui.theme.UdarasaTheme
import com.udarasa.app.util.toDecimalLabel
import com.udarasa.app.util.toTimeZoneLabel
import kotlin.math.roundToInt

@StringRes
fun AqiCategory.labelRes(): Int = when (this) {
    AqiCategory.BAIK -> R.string.aqi_good
    AqiCategory.SEDANG -> R.string.aqi_moderate
    AqiCategory.TIDAK_SEHAT_SENSITIF -> R.string.aqi_unhealthy_sensitive
    AqiCategory.TIDAK_SEHAT -> R.string.aqi_unhealthy
    AqiCategory.SANGAT_TIDAK_SEHAT -> R.string.aqi_very_unhealthy
    AqiCategory.BERBAHAYA -> R.string.aqi_hazardous
}

@Composable
fun AqiCategory.color(): Color = when (this) {
    AqiCategory.BAIK -> UdarasaTheme.colors.aqiBaik
    AqiCategory.SEDANG -> UdarasaTheme.colors.aqiSedang
    AqiCategory.TIDAK_SEHAT_SENSITIF -> UdarasaTheme.colors.aqiTidakSehatSensitif
    AqiCategory.TIDAK_SEHAT -> UdarasaTheme.colors.aqiTidakSehat
    AqiCategory.SANGAT_TIDAK_SEHAT -> UdarasaTheme.colors.aqiSangatTidakSehat
    AqiCategory.BERBAHAYA -> UdarasaTheme.colors.aqiBerbahaya
}

/**
 * String resource yang memuat tautan `<a href>` → teks dengan tautan yang dapat diketuk (dibuka lewat browser).
 * Lisensi Open-Meteo (CC BY 4.0) mewajibkan tautan di setiap tempat datanya ditampilkan.
 */
@Composable
fun linkedStringResource(@StringRes id: Int, vararg formatArgs: Any): AnnotatedString {
    val html = stringResource(id, *formatArgs)
    val linkColor = MaterialTheme.colorScheme.primary
    return remember(html, linkColor) {
        AnnotatedString.fromHtml(
            htmlString = html,
            linkStyles = TextLinkStyles(style = SpanStyle(color = linkColor, textDecoration = TextDecoration.Underline)),
        )
    }
}

/** PM2.5 ditampilkan bulat bila ≥ 10 ("45"), satu desimal bila kecil ("7,4"). */
internal fun Double.toPm25Label(): String = if (this >= 10) roundToInt().toString() else toDecimalLabel()

/**
 * Ringkasan kualitas udara: PM2.5 saat ini (per jam), AQI PM2.5 rata-rata 24 jam (titik warna + kategori), lokasi,
 * dan atribusi sumber. Keduanya diberi label eksplisit karena basis waktunya berbeda dan nilainya bisa tampak bertentangan.
 * Pill AQI disembunyikan bila `usAqiPm25` belum ada (cache lama) agar label "PM2.5" tidak menampilkan AQI gabungan.
 * `airQuality` null → ajakan mengizinkan lokasi.
 */
@Composable
fun AirQualityCard(
    airQuality: AirQuality?,
    placeName: String?,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
) {
    val content: @Composable () -> Unit = {
        Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Air, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.air_quality_title),
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.weight(1f),
                )
                Icon(
                    Icons.Rounded.LocationOn,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(4.dp))
                Text(
                    text = placeName ?: stringResource(R.string.air_quality_place_fallback),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.size(12.dp))
            if (airQuality == null) {
                Text(
                    text = stringResource(R.string.air_quality_empty),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        text = airQuality.pm25?.toPm25Label() ?: stringResource(R.string.value_unavailable),
                        style = MaterialTheme.typography.displayLarge.copy(fontSize = 36.sp, lineHeight = 44.sp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.air_quality_unit_pm25),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(bottom = 6.dp),
                    )
                }
                airQuality.usAqiPm25?.let { aqi ->
                    val category = AqiCategory.fromUsAqi(aqi)
                    Spacer(Modifier.size(12.dp))
                    Text(
                        text = stringResource(R.string.air_quality_aqi_label),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.size(4.dp))
                    Row(
                        modifier = Modifier
                            .background(MaterialTheme.colorScheme.surfaceContainer, CircleShape)
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(Modifier.size(8.dp).background(category.color(), CircleShape))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.air_quality_aqi, aqi, stringResource(category.labelRes())),
                            style = MaterialTheme.typography.labelMedium,
                        )
                    }
                }
                Spacer(Modifier.size(12.dp))
                Text(
                    text = linkedStringResource(R.string.air_quality_footer, airQuality.observedAt.toTimeZoneLabel()),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
    val colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    val elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    if (onClick != null) {
        Card(onClick = onClick, modifier = modifier, colors = colors, elevation = elevation) { content() }
    } else {
        Card(modifier = modifier, colors = colors, elevation = elevation) { content() }
    }
}

@PreviewLightDark
@Composable
private fun AirQualityCardPreview() {
    val sample = AirQuality(
        latitude = -7.7956, longitude = 110.3695, observedAt = 1_796_418_000_000L,
        pm25 = 45.0, pm10 = 60.0, usAqi = 124, isForecast = false, source = "CAMS via Open-Meteo",
        usAqiPm25 = 124,
    )
    UdarasaTheme {
        Column(
            modifier = Modifier.background(MaterialTheme.colorScheme.background).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            AirQualityCard(airQuality = sample, placeName = "Sleman")
            AirQualityCard(airQuality = null, placeName = null)
        }
    }
}
