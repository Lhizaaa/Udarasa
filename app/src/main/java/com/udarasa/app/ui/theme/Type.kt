package com.udarasa.app.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.udarasa.app.R

val PlusJakartaSans = FontFamily(
    Font(R.font.plus_jakarta_sans_regular, FontWeight.Normal),
    Font(R.font.plus_jakarta_sans_medium, FontWeight.Medium),
    Font(R.font.plus_jakarta_sans_semibold, FontWeight.SemiBold),
    Font(R.font.plus_jakarta_sans_bold, FontWeight.Bold),
    Font(R.font.plus_jakarta_sans_extrabold, FontWeight.ExtraBold),
)

private fun style(size: Int, lineHeight: Int, weight: FontWeight, letterSpacing: Double = 0.0) =
    TextStyle(
        fontFamily = PlusJakartaSans,
        fontWeight = weight,
        fontSize = size.sp,
        lineHeight = lineHeight.sp,
        letterSpacing = letterSpacing.sp,
    )

/**
 * Skala tipografi DESIGN.md §2 = text style Figma "Udarasa — UI Mockup" (headline/small, title, body, label).
 * Setiap style menyebut bobotnya sendiri: default M3 (headline/display Regular, titleSmall Medium) terlalu tipis
 * dibanding Figma, yang memakai Bold untuk status/kategori dan SemiBold untuk judul & tautan.
 */
val Typography = Typography(
    displayLarge = style(44, 52, FontWeight.ExtraBold, letterSpacing = -0.5),
    displayMedium = style(40, 48, FontWeight.ExtraBold, letterSpacing = -0.5),
    displaySmall = style(36, 44, FontWeight.ExtraBold, letterSpacing = -0.5),
    headlineLarge = style(32, 40, FontWeight.Bold, letterSpacing = -0.2),
    headlineMedium = style(28, 36, FontWeight.Bold, letterSpacing = -0.2),
    headlineSmall = style(24, 32, FontWeight.Bold, letterSpacing = -0.2),
    titleLarge = style(20, 28, FontWeight.SemiBold),
    titleMedium = style(16, 24, FontWeight.SemiBold),
    titleSmall = style(14, 20, FontWeight.SemiBold, letterSpacing = 0.1),
    bodyLarge = style(16, 24, FontWeight.Normal),
    bodyMedium = style(14, 20, FontWeight.Normal),
    bodySmall = style(12, 16, FontWeight.Normal),
    labelLarge = style(14, 20, FontWeight.SemiBold, letterSpacing = 0.1),
    labelMedium = style(12, 16, FontWeight.Medium, letterSpacing = 0.2),
    labelSmall = style(11, 14, FontWeight.SemiBold, letterSpacing = 0.4),
)

/** Status besar Aman/Hati-hati/Waspada (Figma S03/S05: Bold 30/38). */
val StatusTextStyle = style(30, 38, FontWeight.Bold, letterSpacing = -0.2)
