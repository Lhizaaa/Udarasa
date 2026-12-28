package com.udarasa.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.udarasa.app.domain.model.ThemeMode
import com.udarasa.app.ui.UdarasaApp
import com.udarasa.app.ui.navigation.Screen
import com.udarasa.app.ui.theme.UdarasaTheme

/** Pintu masuk layar; memilih layar awal dan tema. */
class MainActivity : ComponentActivity() {

    private var preferencesLoaded = false

    override fun onCreate(savedInstanceState: Bundle?) {
        val splashScreen = installSplashScreen()
        super.onCreate(savedInstanceState)
        // Tahan splash sampai pengaturan terbaca
        splashScreen.setKeepOnScreenCondition { !preferencesLoaded }
        enableEdgeToEdge()

        val userPreferencesRepository = (application as UdarasaApplication).container.userPreferencesRepository
        setContent {
            val preferences by userPreferencesRepository.userPreferences
                .collectAsStateWithLifecycle(initialValue = null)
            preferences?.let { loaded ->
                SideEffect { preferencesLoaded = true }
                // Layar awal: Beranda bila onboarding selesai, selain itu Onboarding
                val startDestination = rememberSaveable {
                    if (loaded.onboardingCompleted) Screen.Dashboard.route else Screen.Onboarding.route
                }
                // Tema mengikuti pilihan pengguna
                val darkTheme = when (loaded.themeMode) {
                    ThemeMode.SYSTEM -> isSystemInDarkTheme()
                    ThemeMode.LIGHT -> false
                    ThemeMode.DARK -> true
                }
                UdarasaTheme(darkTheme = darkTheme) {
                    UdarasaApp(
                        startDestination = startDestination,
                        showCalculationDetails = loaded.showCalculationDetails,
                    )
                }
            }
        }
    }
}
