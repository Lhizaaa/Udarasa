package com.udarasa.app.ui.navigation

import java.net.URLEncoder

/**
 * Daftar tujuan navigasi beserta rutenya; rute dipakai persis seperti di dokumen desain.
 *
 * Daftar layar dan rutenya.
 */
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

    /**
     * Layar "Asisten Udarasa". Kedua argumen opsional: `prompt` dikirim otomatis sekali saat layar dibuka,
     * `assessmentId` menautkan percakapan ke satu penilaian ([NO_ASSESSMENT_ID] = penilaian terbaru).
     */
    data object Assistant : Screen("assistant?prompt={prompt}&assessmentId={assessmentId}") {
        const val ARG_PROMPT = "prompt"
        const val ARG_ASSESSMENT_ID = "assessmentId"
        const val NO_ASSESSMENT_ID = -1L
        private const val BASE_ROUTE = "assistant"

        fun createRoute(prompt: String? = null, assessmentId: Long? = null): String {
            val params = buildList {
                prompt?.takeIf { it.isNotBlank() }?.let { add("$ARG_PROMPT=${encode(it)}") }
                assessmentId?.let { add("$ARG_ASSESSMENT_ID=$it") }
            }
            return if (params.isEmpty()) BASE_ROUTE else params.joinToString("&", prefix = "$BASE_ROUTE?")
        }

        /** Percent-encoding UTF-8; spasi menjadi `%20` (bukan `+`) agar didekode utuh oleh Navigation. */
        private fun encode(value: String): String = URLEncoder.encode(value, "UTF-8").replace("+", "%20")
    }
}
