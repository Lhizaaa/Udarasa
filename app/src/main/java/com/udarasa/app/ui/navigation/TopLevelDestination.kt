package com.udarasa.app.ui.navigation

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Air
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.rounded.Air
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Person
import androidx.compose.ui.graphics.vector.ImageVector
import com.udarasa.app.R

/**
 * Lima tujuan utama yang tampil di bilah/rel navigasi adaptif; "Asisten" di tengah.
 *
 * Lima tab navigasi bawah.
 */
enum class TopLevelDestination(
    val screen: Screen,
    @StringRes val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
) {
    DASHBOARD(Screen.Dashboard, R.string.nav_dashboard, Icons.Rounded.Home, Icons.Outlined.Home),
    AIR_QUALITY(Screen.AirQuality, R.string.nav_air_quality, Icons.Rounded.Air, Icons.Outlined.Air),
    ASSISTANT(Screen.Assistant, R.string.nav_assistant, Icons.Rounded.ChatBubbleOutline, Icons.Outlined.ChatBubbleOutline),
    HISTORY(Screen.History, R.string.nav_history, Icons.Rounded.History, Icons.Outlined.History),
    SETTINGS(Screen.Settings, R.string.nav_settings, Icons.Rounded.Person, Icons.Outlined.Person),
}
