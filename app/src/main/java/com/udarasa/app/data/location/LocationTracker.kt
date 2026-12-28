package com.udarasa.app.data.location

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Address
import android.location.Geocoder
import android.location.Location
import android.os.Build
import androidx.core.content.ContextCompat
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import com.udarasa.app.data.preferences.UserPreferencesRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.util.Locale
import kotlin.coroutines.resume

/** Batas tunggu `getCurrentLocation` sebelum beralih ke `lastLocation` (emulator/GPS tanpa fix bisa lama). */
const val CURRENT_LOCATION_TIMEOUT_MILLIS = 10_000L

/**
 * Urutan sumber lokasi: [current] (dibatasi [timeoutMillis]) → [last] → [stored]; sumber yang `null` dilewati.
 * Dipisah dari [LocationTracker] agar urutan dan timeout dapat diuji tanpa perangkat.
 */
internal suspend fun <T : Any> firstAvailableLocation(
    current: suspend () -> T?,
    last: suspend () -> T?,
    stored: suspend () -> T?,
    timeoutMillis: Long = CURRENT_LOCATION_TIMEOUT_MILLIS,
): T? = withTimeoutOrNull(timeoutMillis) { current() } ?: last() ?: stored()

/**
 * Lokasi perkiraan (coarse) untuk mengambil kualitas udara setempat. Hanya `ACCESS_COARSE_LOCATION`,
 * tanpa lokasi latar belakang; koordinat terakhir disimpan ke DataStore agar worker dan layar tetap punya
 * koordinat saat perangkat belum mendapat fix lokasi.
 *
 * Pencari lokasi kasar pengguna.
 */
class LocationTracker(
    private val context: Context,
    private val userPreferencesRepository: UserPreferencesRepository,
) {
    private val client by lazy { LocationServices.getFusedLocationProviderClient(context) }

    fun hasLocationPermission(): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED

    /**
     * Lokasi perangkat: `getCurrentLocation(PRIORITY_BALANCED_POWER_ACCURACY)` maksimal 10 detik, lalu `lastLocation`.
     * Lokasi yang didapat disimpan ke DataStore. `null` bila tanpa izin atau kedua sumber tidak tersedia.
     */
    suspend fun getCurrentLocation(): Location? {
        // Tanpa izin lokasi: tidak ada lokasi
        if (!hasLocationPermission()) return null
        // Coba lokasi sekarang (maks 10 detik), lalu lokasi terakhir
        val location = firstAvailableLocation(
            current = { requestCurrentLocation() },
            last = { requestLastLocation() },
            stored = { null },
        )
        // Simpan koordinat untuk worker dan layar
        location?.let { userPreferencesRepository.setLastLocation(it.latitude, it.longitude) }
        return location
    }

    /**
     * Koordinat untuk mengambil data udara: lokasi saat ini → lokasi terakhir perangkat → koordinat terakhir di DataStore.
     * `null` bila ketiganya tidak tersedia.
     */
    suspend fun getCoordinatesOrLastKnown(): Pair<Double, Double>? {
        // Urutan: lokasi sekarang, lalu koordinat tersimpan
        getCurrentLocation()?.let { return it.latitude to it.longitude }
        val preferences = userPreferencesRepository.userPreferences.first()
        val latitude = preferences.lastLatitude ?: return null
        val longitude = preferences.lastLongitude ?: return null
        return latitude to longitude
    }

    /** `await(cancellation)` ikut membatalkan permintaan GMS saat timeout atau coroutine pemanggil dibatalkan. */
    @OptIn(ExperimentalCoroutinesApi::class)
    @SuppressLint("MissingPermission")
    private suspend fun requestCurrentLocation(): Location? = try {
        val cancellation = CancellationTokenSource()
        client.getCurrentLocation(Priority.PRIORITY_BALANCED_POWER_ACCURACY, cancellation.token).await(cancellation)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        null
    }

    @SuppressLint("MissingPermission")
    private suspend fun requestLastLocation(): Location? = try {
        client.lastLocation.await()
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        null
    }

    /**
     * Nama wilayah (mis. "Sleman") untuk koordinat, lewat Geocoder perangkat. `null` bila Geocoder tidak tersedia,
     * offline, atau tidak menemukan alamat — pemanggil menampilkan teks cadangan.
     */
    suspend fun getLocalityName(latitude: Double, longitude: Double): String? {
        // Tanpa Geocoder: tidak ada nama tempat
        if (!Geocoder.isPresent()) return null
        val geocoder = Geocoder(context, Locale.forLanguageTag("id-ID"))
        val address = try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                suspendCancellableCoroutine { continuation ->
                    geocoder.getFromLocation(
                        latitude,
                        longitude,
                        1,
                        object : Geocoder.GeocodeListener {
                            override fun onGeocode(addresses: MutableList<Address>) {
                                continuation.resume(addresses.firstOrNull())
                            }

                            override fun onError(errorMessage: String?) {
                                continuation.resume(null)
                            }
                        },
                    )
                }
            } else {
                withContext(Dispatchers.IO) {
                    @Suppress("DEPRECATION")
                    geocoder.getFromLocation(latitude, longitude, 1)?.firstOrNull()
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            null
        }
        // Pakai nama kabupaten/kota; cadangannya nama wilayah
        return address?.let { it.subAdminArea?.removePrefix("Kabupaten ")?.removePrefix("Kota ") ?: it.locality }
    }
}
