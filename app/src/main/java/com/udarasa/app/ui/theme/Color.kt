package com.udarasa.app.ui.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

// ---- Material 3 — Light (DESIGN.md §1) ----
val PrimaryLight = Color(0xFF0E7C86)
val OnPrimaryLight = Color(0xFFFFFFFF)
val PrimaryContainerLight = Color(0xFFC9EEF0)
val OnPrimaryContainerLight = Color(0xFF002F33)
val SecondaryLight = Color(0xFF3B7FC4)
val SecondaryContainerLight = Color(0xFFDCEBFA)
val OnSecondaryContainerLight = Color(0xFF0B2E52)
val BackgroundLight = Color(0xFFF4F8F9)
val SurfaceLight = Color(0xFFFFFFFF)
val SurfaceContainerLight = Color(0xFFEAF2F3)
val OnSurfaceLight = Color(0xFF102326)
val OnSurfaceVariantLight = Color(0xFF4D6266)
val OutlineLight = Color(0xFFC2D3D6)

// Turunan nada surfaceContainer (tidak ada di tabel DESIGN.md) agar dialog, TimePicker, dll. tidak memakai ungu bawaan M3.
val SurfaceContainerLowestLight = Color(0xFFFFFFFF)
val SurfaceContainerLowLight = Color(0xFFF0F6F7)
val SurfaceContainerHighLight = Color(0xFFE3EDEF)
val SurfaceContainerHighestLight = Color(0xFFDCE8EA)
val OutlineVariantLight = Color(0xFFDCE6E8)

// ---- Material 3 — Dark (DESIGN.md §1) ----
val PrimaryDark = Color(0xFF63D3DB)
val OnPrimaryDark = Color(0xFF00363A)
val PrimaryContainerDark = Color(0xFF0B4F55)
val OnPrimaryContainerDark = Color(0xFFC9EEF0)
val SecondaryDark = Color(0xFF9CC6F2)
val SecondaryContainerDark = Color(0xFF1E4A75)
val OnSecondaryContainerDark = Color(0xFFDCEBFA)
val BackgroundDark = Color(0xFF0B1517)
val SurfaceDark = Color(0xFF122023)
val SurfaceContainerDark = Color(0xFF1A2B2E)
val OnSurfaceDark = Color(0xFFE3EEF0)
val OnSurfaceVariantDark = Color(0xFFA8BEC2)
val OutlineDark = Color(0xFF3C5256)

val SurfaceContainerLowestDark = Color(0xFF081113)
val SurfaceContainerLowDark = Color(0xFF152427)
val SurfaceContainerHighDark = Color(0xFF213235)
val SurfaceContainerHighestDark = Color(0xFF2B3C3F)
val OutlineVariantDark = Color(0xFF2A3C40)

// ---- Zona aksi — Light ----
val ZoneGreenLight = Color(0xFF2E9E5B)
val ZoneGreenContainerLight = Color(0xFFE2F4E9)
val OnZoneGreenContainerLight = Color(0xFF0F4D2A)
val ZoneYellowLight = Color(0xFFE8A317)
val ZoneYellowContainerLight = Color(0xFFFFF3D6)
val OnZoneYellowContainerLight = Color(0xFF5A3D00)
val ZoneRedLight = Color(0xFFD64545)
val ZoneRedContainerLight = Color(0xFFFCE4E4)
val OnZoneRedContainerLight = Color(0xFF6B1414)

// ---- Zona aksi — Dark ----
val ZoneGreenDark = Color(0xFF5CC98A)
val ZoneGreenContainerDark = Color(0xFF133523)
val OnZoneGreenContainerDark = Color(0xFFC9F0D8)
val ZoneYellowDark = Color(0xFFF5C04E)
val ZoneYellowContainerDark = Color(0xFF3D2E08)
val OnZoneYellowContainerDark = Color(0xFFFFE7B0)
val ZoneRedDark = Color(0xFFF07B7B)
val ZoneRedContainerDark = Color(0xFF431818)
val OnZoneRedContainerDark = Color(0xFFFFD9D9)

// ---- Langit hero ----
val SkyBaikLight = Color(0xFFD7F1F5)
val SkySedangLight = Color(0xFFFFF0CC)
val SkyBurukLight = Color(0xFFF8DCD2)
val SkyBaikDark = Color(0xFF10343A)
val SkySedangDark = Color(0xFF3A3215)
val SkyBurukDark = Color(0xFF3D2420)

// ---- AQI (sama di kedua mode) ----
val AqiBaik = Color(0xFF3FB66B)
val AqiSedang = Color(0xFFF2C94C)
val AqiTidakSehatSensitif = Color(0xFFF2994A)
val AqiTidakSehat = Color(0xFFE04F4F)
val AqiSangatTidakSehat = Color(0xFF8E5BD6)
val AqiBerbahaya = Color(0xFF7A1F3D)

val LightColorScheme = lightColorScheme(
    primary = PrimaryLight,
    onPrimary = OnPrimaryLight,
    primaryContainer = PrimaryContainerLight,
    onPrimaryContainer = OnPrimaryContainerLight,
    secondary = SecondaryLight,
    secondaryContainer = SecondaryContainerLight,
    onSecondaryContainer = OnSecondaryContainerLight,
    background = BackgroundLight,
    onBackground = OnSurfaceLight,
    surface = SurfaceLight,
    surfaceContainer = SurfaceContainerLight,
    surfaceContainerLowest = SurfaceContainerLowestLight,
    surfaceContainerLow = SurfaceContainerLowLight,
    surfaceContainerHigh = SurfaceContainerHighLight,
    surfaceContainerHighest = SurfaceContainerHighestLight,
    surfaceVariant = SurfaceContainerHighestLight,
    surfaceBright = SurfaceLight,
    onSurface = OnSurfaceLight,
    onSurfaceVariant = OnSurfaceVariantLight,
    outline = OutlineLight,
    outlineVariant = OutlineVariantLight,
)

val DarkColorScheme = darkColorScheme(
    primary = PrimaryDark,
    onPrimary = OnPrimaryDark,
    primaryContainer = PrimaryContainerDark,
    onPrimaryContainer = OnPrimaryContainerDark,
    secondary = SecondaryDark,
    secondaryContainer = SecondaryContainerDark,
    onSecondaryContainer = OnSecondaryContainerDark,
    background = BackgroundDark,
    onBackground = OnSurfaceDark,
    surface = SurfaceDark,
    surfaceContainer = SurfaceContainerDark,
    surfaceContainerLowest = SurfaceContainerLowestDark,
    surfaceContainerLow = SurfaceContainerLowDark,
    surfaceContainerHigh = SurfaceContainerHighDark,
    surfaceContainerHighest = SurfaceContainerHighestDark,
    surfaceVariant = SurfaceContainerHighestDark,
    surfaceBright = SurfaceContainerHighestDark,
    onSurface = OnSurfaceDark,
    onSurfaceVariant = OnSurfaceVariantDark,
    outline = OutlineDark,
    outlineVariant = OutlineVariantDark,
)

/**
 * Warna semantik di luar `ColorScheme` M3: zona aksi PEF, latar langit hero, dan kategori AQI.
 * Dipisah agar warna klinis tidak bercampur dengan warna identitas, diakses lewat `UdarasaTheme.colors`.
 */
@Immutable
data class UdarasaColors(
    val zoneGreen: Color,
    val zoneGreenContainer: Color,
    val onZoneGreenContainer: Color,
    val zoneYellow: Color,
    val zoneYellowContainer: Color,
    val onZoneYellowContainer: Color,
    val zoneRed: Color,
    val zoneRedContainer: Color,
    val onZoneRedContainer: Color,
    val skyBaik: Color,
    val skySedang: Color,
    val skyBuruk: Color,
    val aqiBaik: Color = AqiBaik,
    val aqiSedang: Color = AqiSedang,
    val aqiTidakSehatSensitif: Color = AqiTidakSehatSensitif,
    val aqiTidakSehat: Color = AqiTidakSehat,
    val aqiSangatTidakSehat: Color = AqiSangatTidakSehat,
    val aqiBerbahaya: Color = AqiBerbahaya,
)

val LightUdarasaColors = UdarasaColors(
    zoneGreen = ZoneGreenLight,
    zoneGreenContainer = ZoneGreenContainerLight,
    onZoneGreenContainer = OnZoneGreenContainerLight,
    zoneYellow = ZoneYellowLight,
    zoneYellowContainer = ZoneYellowContainerLight,
    onZoneYellowContainer = OnZoneYellowContainerLight,
    zoneRed = ZoneRedLight,
    zoneRedContainer = ZoneRedContainerLight,
    onZoneRedContainer = OnZoneRedContainerLight,
    skyBaik = SkyBaikLight,
    skySedang = SkySedangLight,
    skyBuruk = SkyBurukLight,
)

val DarkUdarasaColors = UdarasaColors(
    zoneGreen = ZoneGreenDark,
    zoneGreenContainer = ZoneGreenContainerDark,
    onZoneGreenContainer = OnZoneGreenContainerDark,
    zoneYellow = ZoneYellowDark,
    zoneYellowContainer = ZoneYellowContainerDark,
    onZoneYellowContainer = OnZoneYellowContainerDark,
    zoneRed = ZoneRedDark,
    zoneRedContainer = ZoneRedContainerDark,
    onZoneRedContainer = OnZoneRedContainerDark,
    skyBaik = SkyBaikDark,
    skySedang = SkySedangDark,
    skyBuruk = SkyBurukDark,
)

val LocalUdarasaColors = staticCompositionLocalOf { LightUdarasaColors }
