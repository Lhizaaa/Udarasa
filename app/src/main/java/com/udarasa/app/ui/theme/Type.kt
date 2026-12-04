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

private val Base = Typography()

private fun TextStyle.jakarta() = copy(fontFamily = PlusJakartaSans)

private fun style(size: Int, lineHeight: Int, weight: FontWeight, letterSpacing: Double = 0.0) =
    TextStyle(
        fontFamily = PlusJakartaSans,
        fontWeight = weight,
        fontSize = size.sp,
        lineHeight = lineHeight.sp,
        letterSpacing = letterSpacing.sp,
    )

/** Skala tipografi DESIGN.md §2; style yang tidak tercantum memakai default M3 dengan Plus Jakarta Sans. */
val Typography = Typography(
    displayLarge = style(44, 52, FontWeight.ExtraBold, letterSpacing = -0.5),
    displayMedium = Base.displayMedium.jakarta(),
    displaySmall = Base.displaySmall.jakarta(),
    headlineLarge = Base.headlineLarge.jakarta(),
    headlineMedium = Base.headlineMedium.jakarta(),
    headlineSmall = style(24, 32, FontWeight.Bold),
    titleLarge = style(20, 28, FontWeight.SemiBold),
    titleMedium = style(16, 24, FontWeight.SemiBold),
    titleSmall = Base.titleSmall.jakarta(),
    bodyLarge = style(16, 24, FontWeight.Normal),
    bodyMedium = style(14, 20, FontWeight.Normal),
    bodySmall = Base.bodySmall.jakarta(),
    labelLarge = style(14, 20, FontWeight.SemiBold),
    labelMedium = style(12, 16, FontWeight.Medium),
    labelSmall = style(11, 14, FontWeight.SemiBold, letterSpacing = 0.4),
)
