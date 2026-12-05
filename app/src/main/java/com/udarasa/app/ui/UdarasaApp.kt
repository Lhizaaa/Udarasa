package com.udarasa.app.ui

import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ShortNavigationBarItemDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.WideNavigationRailDefaults
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteDefaults
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteItem
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteScaffold
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteScaffoldValue
import androidx.compose.material3.adaptive.navigationsuite.rememberNavigationSuiteScaffoldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavHostController
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.udarasa.app.ui.navigation.Screen
import com.udarasa.app.ui.navigation.TopLevelDestination
import com.udarasa.app.ui.navigation.UdarasaNavHost
import com.udarasa.app.ui.navigation.navigateToTopLevel

/**
 * Kerangka aplikasi: navigasi adaptif (bar/rail) yang hanya tampil di lima tujuan utama, dan disembunyikan
 * selama keyboard terbuka agar kolom input (mis. layar Tanya) menempel tepat di atas keyboard.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun UdarasaApp(
    startDestination: String,
    modifier: Modifier = Modifier,
    navController: NavHostController = rememberNavController(),
) {
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = backStackEntry?.destination
    val currentTopLevel = TopLevelDestination.entries.firstOrNull { destination ->
        currentDestination?.hierarchy?.any { it.route == destination.screen.route } == true
    }
    val isTopLevel = currentTopLevel != null || (currentDestination == null && startDestination != Screen.Onboarding.route)
    val showNavigation = isTopLevel && !WindowInsets.isImeVisible

    val navigationState = rememberNavigationSuiteScaffoldState(
        initialValue = if (startDestination == Screen.Onboarding.route) {
            NavigationSuiteScaffoldValue.Hidden
        } else {
            NavigationSuiteScaffoldValue.Visible
        },
    )
    LaunchedEffect(showNavigation) {
        if (showNavigation) navigationState.show() else navigationState.hide()
    }

    val itemColors = ShortNavigationBarItemDefaults.colors(
        selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
        selectedTextColorTopIconPosition = MaterialTheme.colorScheme.onSurface,
        selectedTextColorStartIconPosition = MaterialTheme.colorScheme.onSurface,
        selectedIndicatorColor = MaterialTheme.colorScheme.primaryContainer,
        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
    )

    NavigationSuiteScaffold(
        modifier = modifier,
        state = navigationState,
        navigationSuiteColors = NavigationSuiteDefaults.colors(
            shortNavigationBarContainerColor = MaterialTheme.colorScheme.surface,
            navigationBarContainerColor = MaterialTheme.colorScheme.surface,
            navigationRailContainerColor = MaterialTheme.colorScheme.surface,
            wideNavigationRailColors = WideNavigationRailDefaults.colors(
                containerColor = MaterialTheme.colorScheme.surface,
            ),
        ),
        navigationItems = {
            TopLevelDestination.entries.forEach { destination ->
                val selected = destination == currentTopLevel
                NavigationSuiteItem(
                    selected = selected,
                    onClick = { navController.navigateToTopLevel(destination) },
                    icon = {
                        Icon(
                            imageVector = if (selected) destination.selectedIcon else destination.unselectedIcon,
                            contentDescription = null,
                        )
                    },
                    label = { Text(stringResource(destination.labelRes)) },
                    colors = itemColors,
                )
            }
        },
    ) {
        UdarasaNavHost(navController = navController, startDestination = startDestination)
    }
}
