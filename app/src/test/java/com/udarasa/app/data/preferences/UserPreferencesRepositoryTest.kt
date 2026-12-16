package com.udarasa.app.data.preferences

import com.udarasa.app.domain.model.UserPreferences
import com.udarasa.app.testutil.InMemoryPreferencesDataStore
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class UserPreferencesRepositoryTest {

    private val dispatcher = StandardTestDispatcher()
    private val repository = UserPreferencesRepository(InMemoryPreferencesDataStore(), ioDispatcher = dispatcher)

    @Test
    fun showCalculationDetails_defaultsToFalse() = runTest(dispatcher) {
        val preferences = repository.userPreferences.first()

        assertFalse(preferences.showCalculationDetails)
        assertEquals(UserPreferences(), preferences)
    }

    @Test
    fun setShowCalculationDetails_persistsBothWays() = runTest(dispatcher) {
        repository.setShowCalculationDetails(true)
        assertTrue(repository.userPreferences.first().showCalculationDetails)

        repository.setShowCalculationDetails(false)
        assertFalse(repository.userPreferences.first().showCalculationDetails)
    }

    @Test
    fun setShowCalculationDetails_leavesOtherPreferencesUntouched() = runTest(dispatcher) {
        repository.setUserName("Raka")
        repository.setAiConsentGiven(true)

        repository.setShowCalculationDetails(true)

        val preferences = repository.userPreferences.first()
        assertEquals("Raka", preferences.userName)
        assertTrue(preferences.aiConsentGiven)
        assertTrue(preferences.showCalculationDetails)
    }

    @Test
    fun startPefBaselineSearch_clearsBestAndSetsStart() = runTest(dispatcher) {
        repository.setPersonalBestPef(500, updatedAt = 10L)

        repository.startPefBaselineSearch(startedAt = 20L)

        val preferences = repository.userPreferences.first()
        assertNull(preferences.personalBestPef)
        assertNull(preferences.bestPefUpdatedAt)
        assertEquals(20L, preferences.pefBaselineStartedAt)
        assertTrue(preferences.isSearchingBestPef)
    }

    @Test
    fun setPersonalBestPef_setsUpdateDateAndEndsSearch() = runTest(dispatcher) {
        repository.startPefBaselineSearch(startedAt = 20L)

        repository.setPersonalBestPef(450, updatedAt = 30L)

        val preferences = repository.userPreferences.first()
        assertEquals(450, preferences.personalBestPef)
        assertEquals(30L, preferences.bestPefUpdatedAt)
        assertNull(preferences.pefBaselineStartedAt)
        assertFalse(preferences.isSearchingBestPef)
    }
}
