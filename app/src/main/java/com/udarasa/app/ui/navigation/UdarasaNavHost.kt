package com.udarasa.app.ui.navigation

import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.udarasa.app.ui.AppViewModelProvider
import com.udarasa.app.ui.airquality.AirQualityScreen
import com.udarasa.app.ui.assistant.AssistantScreen
import com.udarasa.app.ui.dashboard.DashboardScreen
import com.udarasa.app.ui.history.HistoryScreen
import com.udarasa.app.ui.medication.MedicationScreen
import com.udarasa.app.ui.onboarding.OnboardingScreen
import com.udarasa.app.ui.peakflow.PeakFlowScreen
import com.udarasa.app.ui.result.RiskResultScreen
import com.udarasa.app.ui.settings.SettingsScreen
import com.udarasa.app.ui.symptom.SymptomCheckScreen

private const val TRANSITION_MILLIS = 250

/**
 * Graf navigasi aplikasi: 10 rute sesuai `Screen`; tab utama memakai [navigateToTopLevel].
 *
 * Peta perpindahan antar layar.
 */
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
        // Tiap composable(...) mendaftarkan satu layar beserta aksi navigasinya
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
                onAskAssistant = { prompt, id -> navController.navigateToAssistant(prompt = prompt, assessmentId = id) },
            )
        }
        composable(Screen.PeakFlow.route) {
            PeakFlowScreen(
                viewModel = viewModel(factory = AppViewModelProvider.Factory),
                onNavigateBack = { navController.popBackStack() },
                onNavigateToSymptomCheck = {
                    navController.navigate(Screen.SymptomCheck.route) {
                        popUpTo(Screen.PeakFlow.route) { inclusive = true }
                    }
                },
                onNavigateToSettings = { navController.navigateToTopLevel(TopLevelDestination.SETTINGS) },
            )
        }
        composable(Screen.AirQuality.route) {
            AirQualityScreen(viewModel = viewModel(factory = AppViewModelProvider.Factory))
        }
        composable(
            route = Screen.Assistant.route,
            arguments = listOf(
                navArgument(Screen.Assistant.ARG_PROMPT) {
                    type = NavType.StringType
                    nullable = true
                    defaultValue = null
                },
                navArgument(Screen.Assistant.ARG_ASSESSMENT_ID) {
                    type = NavType.LongType
                    defaultValue = Screen.Assistant.NO_ASSESSMENT_ID
                },
            ),
        ) {
            AssistantScreen(
                viewModel = viewModel(factory = AppViewModelProvider.Factory),
                onDeclineConsent = { navController.navigateToTopLevel(TopLevelDestination.DASHBOARD) },
            )
        }
        composable(Screen.History.route) {
            HistoryScreen(
                viewModel = viewModel(factory = AppViewModelProvider.Factory),
                onNavigateToResult = { id -> navController.navigate(Screen.RiskResult.createRoute(id)) },
            )
        }
        composable(Screen.Medication.route) {
            MedicationScreen(
                viewModel = viewModel(factory = AppViewModelProvider.Factory),
                onNavigateBack = { navController.popBackStack() },
            )
        }
        composable(Screen.Settings.route) {
            SettingsScreen(viewModel = viewModel(factory = AppViewModelProvider.Factory))
        }
    }
}

/**
 * Pindah tab utama tanpa menumpuk back stack; status tiap tab disimpan dan dipulihkan.
 * Beranda (tujuan awal) cukup di-*pop* ke akarnya: memakai `restoreState` di sini akan memulihkan tumpukan yang
 * baru saja disimpan (mis. layar Tanya yang dibuka dari chip Beranda), sehingga pengguna tidak bisa kembali ke Beranda.
 * Tab Tanya memakai rute konkret tanpa argumen (pola rutenya memuat placeholder `{prompt}`).
 */
fun NavHostController.navigateToTopLevel(destination: TopLevelDestination) {
    // Beranda: cukup kembali ke dasar tumpukan layar
    if (destination == TopLevelDestination.DASHBOARD) {
        if (currentDestination?.route == Screen.Dashboard.route) return
        if (popBackStack(Screen.Dashboard.route, inclusive = false, saveState = true)) return
    }
    val route = when (destination) {
        TopLevelDestination.ASSISTANT -> Screen.Assistant.createRoute()
        else -> destination.screen.route
    }
    navigate(route) {
        popUpTo(Screen.Dashboard.route) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}

/**
 * Membuka Tanya dari konteks (chip "Tanya kenapa?" di Beranda, "Tanya lebih lanjut" di Hasil Risiko) sebagai perpindahan
 * ke tab Tanya: tumpukan tab asal disimpan, dan argumen baru selalu dipakai (tanpa `restoreState`).
 */
fun NavHostController.navigateToAssistant(prompt: String? = null, assessmentId: Long? = null) {
    navigate(Screen.Assistant.createRoute(prompt = prompt, assessmentId = assessmentId)) {
        popUpTo(Screen.Dashboard.route) { saveState = true }
        launchSingleTop = true
    }
}
