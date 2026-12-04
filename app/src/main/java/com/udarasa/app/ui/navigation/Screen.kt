package com.udarasa.app.ui.navigation

/** Daftar tujuan navigasi beserta rutenya; rute dipakai persis seperti di dokumen desain. */
sealed class Screen(val route: String) {
    data object Onboarding : Screen("onboarding")
    data object Dashboard : Screen("dashboard")
    data object SymptomCheck : Screen("symptom_check")
    data object PeakFlow : Screen("peak_flow")
    data object AirQuality : Screen("air_quality")
    data object History : Screen("history")
    data object Medication : Screen("medication")
    data object Settings : Screen("settings")

    data object RiskResult : Screen("risk_result/{assessmentId}") {
        const val ARG_ASSESSMENT_ID = "assessmentId"

        fun createRoute(id: Long): String = "risk_result/$id"
    }
}
