package com.udarasa.app.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.udarasa.app.domain.model.ThemeMode
import com.udarasa.app.domain.model.UserPreferences
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.io.IOException

internal val Context.userPreferencesDataStore: DataStore<Preferences> by preferencesDataStore(name = "user_preferences")

/**
 * Preferensi pengguna di DataStore. Gagal baca (IOException) diperlakukan sebagai preferensi kosong
 * sehingga aplikasi tetap berjalan dengan nilai default [UserPreferences].
 *
 * Penyimpan pengaturan pengguna (DataStore).
 */
class UserPreferencesRepository(
    private val dataStore: DataStore<Preferences>,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) {
    private object Keys {
        val USER_NAME = stringPreferencesKey("user_name")
        val PERSONAL_BEST_PEF = intPreferencesKey("personal_best_pef")
        val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
        val REMINDER_HOUR = intPreferencesKey("reminder_hour")
        val REMINDER_MINUTE = intPreferencesKey("reminder_minute")
        val NOTIFICATIONS_ENABLED = booleanPreferencesKey("notifications_enabled")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val LAST_LATITUDE = doublePreferencesKey("last_latitude")
        val LAST_LONGITUDE = doublePreferencesKey("last_longitude")
        val AI_CONSENT_GIVEN = booleanPreferencesKey("ai_consent_given")
        val SHOW_CALCULATION_DETAILS = booleanPreferencesKey("show_calculation_details")
        val PEF_BASELINE_STARTED_AT = longPreferencesKey("pef_baseline_started_at")
        val BEST_PEF_UPDATED_AT = longPreferencesKey("best_pef_updated_at")
    }

    private val defaults = UserPreferences()

    val userPreferences: Flow<UserPreferences> = dataStore.data
        .catch { error -> if (error is IOException) emit(emptyPreferences()) else throw error }
        .map { prefs ->
            UserPreferences(
                userName = prefs[Keys.USER_NAME] ?: defaults.userName,
                personalBestPef = prefs[Keys.PERSONAL_BEST_PEF],
                onboardingCompleted = prefs[Keys.ONBOARDING_COMPLETED] ?: defaults.onboardingCompleted,
                reminderHour = prefs[Keys.REMINDER_HOUR] ?: defaults.reminderHour,
                reminderMinute = prefs[Keys.REMINDER_MINUTE] ?: defaults.reminderMinute,
                notificationsEnabled = prefs[Keys.NOTIFICATIONS_ENABLED] ?: defaults.notificationsEnabled,
                themeMode = prefs[Keys.THEME_MODE]
                    ?.let { name -> ThemeMode.entries.firstOrNull { it.name == name } }
                    ?: defaults.themeMode,
                lastLatitude = prefs[Keys.LAST_LATITUDE],
                lastLongitude = prefs[Keys.LAST_LONGITUDE],
                aiConsentGiven = prefs[Keys.AI_CONSENT_GIVEN] ?: defaults.aiConsentGiven,
                showCalculationDetails = prefs[Keys.SHOW_CALCULATION_DETAILS] ?: defaults.showCalculationDetails,
                pefBaselineStartedAt = prefs[Keys.PEF_BASELINE_STARTED_AT],
                bestPefUpdatedAt = prefs[Keys.BEST_PEF_UPDATED_AT],
            )
        }

    suspend fun setUserName(name: String) = update { it[Keys.USER_NAME] = name }

    /** Menetapkan angka tiupan terbaik (manual, onboarding, atau hasil pencarian) dan mengakhiri pencarian. */
    suspend fun setPersonalBestPef(valueLpm: Int, updatedAt: Long) = update {
        it[Keys.PERSONAL_BEST_PEF] = valueLpm
        it[Keys.BEST_PEF_UPDATED_AT] = updatedAt
        it.remove(Keys.PEF_BASELINE_STARTED_AT)
    }

    /** Memulai (ulang) pencarian angka terbaik 2 minggu: angka terbaik lama dihapus agar %PEF tidak dipakai. */
    suspend fun startPefBaselineSearch(startedAt: Long) = update {
        it.remove(Keys.PERSONAL_BEST_PEF)
        it.remove(Keys.BEST_PEF_UPDATED_AT)
        it[Keys.PEF_BASELINE_STARTED_AT] = startedAt
    }

    suspend fun setOnboardingCompleted(completed: Boolean) = update { it[Keys.ONBOARDING_COMPLETED] = completed }

    suspend fun setReminderTime(hour: Int, minute: Int) = update {
        it[Keys.REMINDER_HOUR] = hour
        it[Keys.REMINDER_MINUTE] = minute
    }

    suspend fun setNotificationsEnabled(enabled: Boolean) = update { it[Keys.NOTIFICATIONS_ENABLED] = enabled }

    suspend fun setThemeMode(mode: ThemeMode) = update { it[Keys.THEME_MODE] = mode.name }

    suspend fun setLastLocation(latitude: Double, longitude: Double) = update {
        it[Keys.LAST_LATITUDE] = latitude
        it[Keys.LAST_LONGITUDE] = longitude
    }

    suspend fun setAiConsentGiven(given: Boolean) = update { it[Keys.AI_CONSENT_GIVEN] = given }

    suspend fun setShowCalculationDetails(enabled: Boolean) = update { it[Keys.SHOW_CALCULATION_DETAILS] = enabled }

    private suspend fun update(transform: (MutablePreferences) -> Unit) {
        withContext(ioDispatcher) {
            dataStore.edit { prefs -> transform(prefs) }
        }
    }
}
