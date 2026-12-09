package com.udarasa.app.domain.model

/**
 * Preferensi pengguna yang disimpan di DataStore. Koordinat terakhir dipakai worker
 * karena aplikasi tidak meminta izin lokasi latar belakang. [aiConsentGiven] = persetujuan sekali
 * sebelum konteks penilaian dikirim ke asisten AI. [showCalculationDetails] = sakelar "Detail perhitungan":
 * bawaan mati agar pengguna awam hanya melihat kata (Aman/Hati-hati/Waspada), bukan skor dan aturan fuzzy.
 */
data class UserPreferences(
    val userName: String = "",
    val personalBestPef: Int? = null,
    val onboardingCompleted: Boolean = false,
    val reminderHour: Int = 7,
    val reminderMinute: Int = 0,
    val notificationsEnabled: Boolean = true,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val lastLatitude: Double? = null,
    val lastLongitude: Double? = null,
    val aiConsentGiven: Boolean = false,
    val showCalculationDetails: Boolean = false,
)
