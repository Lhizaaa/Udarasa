package com.udarasa.app.data.preferences

import com.udarasa.app.domain.model.UserPreferences
import com.udarasa.app.testutil.InMemoryPreferencesDataStore
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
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
}
