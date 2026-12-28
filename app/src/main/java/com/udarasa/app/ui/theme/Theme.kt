package com.udarasa.app.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.platform.LocalContext

/**
 * Tema Udarasa. `dynamicColor` default `false` agar identitas teal konsisten di semua perangkat;
 * pemilihan `darkTheme` dari `ThemeMode` (DataStore) dilakukan oleh pemanggil.
 *
 * Pembungkus tema aplikasi.
 */
@Composable
fun UdarasaTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit,
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> DarkColorScheme
        else -> LightColorScheme
    }
    val udarasaColors = if (darkTheme) DarkUdarasaColors else LightUdarasaColors

    CompositionLocalProvider(LocalUdarasaColors provides udarasaColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            shapes = Shapes,
            content = content,
        )
    }
}

/**
 * Akses warna tambahan Udarasa, mis. `UdarasaTheme.colors.zoneGreen`.
 *
 * Akses warna tambahan Udarasa.
 */
object UdarasaTheme {
    val colors: UdarasaColors
        @Composable
        @ReadOnlyComposable
        get() = LocalUdarasaColors.current
}
