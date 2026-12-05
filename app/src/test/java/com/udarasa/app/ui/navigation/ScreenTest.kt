package com.udarasa.app.ui.navigation

import org.junit.Assert.assertEquals
import org.junit.Test
import java.net.URLDecoder

class ScreenTest {

    @Test
    fun assistantCreateRoute_withoutArguments_isBaseRoute() {
        assertEquals("assistant", Screen.Assistant.createRoute())
        assertEquals("assistant", Screen.Assistant.createRoute(prompt = "   "))
    }

    @Test
    fun assistantCreateRoute_encodesPromptAndAppendsAssessmentId() {
        val route = Screen.Assistant.createRoute("Kenapa risiko saya menengah hari ini?", 42L)

        assertEquals("assistant?prompt=Kenapa%20risiko%20saya%20menengah%20hari%20ini%3F&assessmentId=42", route)
    }

    @Test
    fun assistantCreateRoute_promptRoundTripsWithSpecialCharacters() {
        val prompt = "PM2.5 ≥ 37,5 & zona kuning? 100%"
        val route = Screen.Assistant.createRoute(prompt)

        val encoded = route.removePrefix("assistant?prompt=")
        assertEquals(false, encoded.contains(' ') || encoded.contains('&') || encoded.contains('+'))
        assertEquals(prompt, URLDecoder.decode(encoded, "UTF-8"))
    }

    @Test
    fun assistantCreateRoute_onlyAssessmentId() {
        assertEquals("assistant?assessmentId=7", Screen.Assistant.createRoute(assessmentId = 7L))
    }

    @Test
    fun assistantRoutePattern_matchesDocument() {
        assertEquals("assistant?prompt={prompt}&assessmentId={assessmentId}", Screen.Assistant.route)
    }
}
