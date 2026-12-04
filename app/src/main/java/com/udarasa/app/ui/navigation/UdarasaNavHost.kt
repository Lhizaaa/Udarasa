package com.udarasa.app.ui.navigation

import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.udarasa.app.R
import com.udarasa.app.ui.AppViewModelProvider
import com.udarasa.app.ui.dashboard.DashboardScreen
import com.udarasa.app.ui.onboarding.OnboardingScreen
import com.udarasa.app.ui.result.RiskResultScreen
import com.udarasa.app.ui.symptom.SymptomCheckScreen

private const val TRANSITION_MILLIS = 250

/** Graf navigasi aplikasi. Layar PEF, Udara, Riwayat, Obat, dan Profil masih berupa layar sementara. */
@Composable
fun UdarasaNavHost(
    navController: NavHostController,
    startDestination: String,
    modifier: Modifier = Modifier,
) {
    NavHost(
        navController = navController,
        startDestination = startDestination,
        modifier = modifier,
        enterTransition = {
            fadeIn(tween(TRANSITION_MILLIS)) + slideInHorizontally(tween(TRANSITION_MILLIS)) { it / 8 }
        },
        exitTransition = { fadeOut(tween(TRANSITION_MILLIS)) },
        popEnterTransition = { fadeIn(tween(TRANSITION_MILLIS)) },
        popExitTransition = {
            fadeOut(tween(TRANSITION_MILLIS)) + slideOutHorizontally(tween(TRANSITION_MILLIS)) { it / 8 }
        },
    ) {
        composable(Screen.Onboarding.route) {
            OnboardingScreen(
                viewModel = viewModel(factory = AppViewModelProvider.Factory),
                onFinished = {
                    navController.navigate(Screen.Dashboard.route) {
                        popUpTo(Screen.Onboarding.route) { inclusive = true }
                    }
                },
            )
        }
        composable(Screen.Dashboard.route) {
            DashboardScreen(
                viewModel = viewModel(factory = AppViewModelProvider.Factory),
                onNavigateToSymptomCheck = { navController.navigate(Screen.SymptomCheck.route) },
                onNavigateToPeakFlow = { navController.navigate(Screen.PeakFlow.route) },
                onNavigateToMedication = { navController.navigate(Screen.Medication.route) },
                onNavigateToAirQuality = { navController.navigateToTopLevel(TopLevelDestination.AIR_QUALITY) },
                onNavigateToSettings = { navController.navigateToTopLevel(TopLevelDestination.SETTINGS) },
                onNavigateToResult = { id -> navController.navigate(Screen.RiskResult.createRoute(id)) },
            )
        }
        composable(Screen.SymptomCheck.route) {
            SymptomCheckScreen(
                viewModel = viewModel(factory = AppViewModelProvider.Factory),
                onNavigateBack = { navController.popBackStack() },
                onNavigateToResult = { id ->
                    navController.navigate(Screen.RiskResult.createRoute(id)) {
                        popUpTo(Screen.SymptomCheck.route) { inclusive = true }
                    }
                },
            )
        }
        composable(
            route = Screen.RiskResult.route,
            arguments = listOf(navArgument(Screen.RiskResult.ARG_ASSESSMENT_ID) { type = NavType.LongType }),
        ) {
            RiskResultScreen(
                viewModel = viewModel(factory = AppViewModelProvider.Factory),
                onNavigateBack = { navController.popBackStack() },
            )
        }
        composable(Screen.PeakFlow.route) { ComingSoonScreen(onNavigateBack = { navController.popBackStack() }) }
        composable(Screen.Medication.route) { ComingSoonScreen(onNavigateBack = { navController.popBackStack() }) }
        composable(Screen.AirQuality.route) { ComingSoonScreen(onNavigateBack = null) }
        composable(Screen.History.route) { ComingSoonScreen(onNavigateBack = null) }
        composable(Screen.Settings.route) { ComingSoonScreen(onNavigateBack = null) }
    }
}

/** Pindah tab utama tanpa menumpuk back stack; status tiap tab disimpan dan dipulihkan. */
fun NavHostController.navigateToTopLevel(destination: TopLevelDestination) {
    navigate(destination.screen.route) {
        popUpTo(Screen.Dashboard.route) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ComingSoonScreen(onNavigateBack: (() -> Unit)?, modifier: Modifier = Modifier) {
    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = {},
                navigationIcon = {
                    onNavigateBack?.let { onBack ->
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, stringResource(R.string.action_back))
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterVertically),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(stringResource(R.string.coming_soon_title), style = MaterialTheme.typography.titleLarge)
            Text(
                text = stringResource(R.string.coming_soon_body),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
    }
}
