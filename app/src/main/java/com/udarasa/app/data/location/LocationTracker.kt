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
import java.util.Locale
import kotlin.coroutines.resume

/**
 * Lokasi perkiraan (coarse) untuk mengambil kualitas udara setempat. Hanya `ACCESS_COARSE_LOCATION`,
 * tanpa lokasi latar belakang; koordinat terakhir disimpan ke DataStore agar worker dapat memakainya.
 */
class LocationTracker(
    private val context: Context,
    private val userPreferencesRepository: UserPreferencesRepository,
) {
    private val client by lazy { LocationServices.getFusedLocationProviderClient(context) }

    fun hasLocationPermission(): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED

    /** Lokasi saat ini (fallback ke lokasi terakhir yang diketahui); `null` bila tanpa izin atau tidak tersedia. */
    // await(cancellation) membatalkan permintaan lokasi bila coroutine pemanggil dibatalkan.
    @OptIn(ExperimentalCoroutinesApi::class)
    @SuppressLint("MissingPermission")
    suspend fun getCurrentLocation(): Location? {
        if (!hasLocationPermission()) return null
        val location = try {
            val cancellation = CancellationTokenSource()
            client.getCurrentLocation(Priority.PRIORITY_BALANCED_POWER_ACCURACY, cancellation.token).await(cancellation)
                ?: client.lastLocation.await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            null
        }
        location?.let { userPreferencesRepository.setLastLocation(it.latitude, it.longitude) }
        return location
    }

    /**
     * Koordinat untuk mengambil data udara: lokasi saat ini bila ada, selain itu koordinat terakhir di DataStore.
     * `null` bila keduanya tidak tersedia (izin belum pernah diberikan).
     */
    suspend fun getCoordinatesOrLastKnown(): Pair<Double, Double>? {
        getCurrentLocation()?.let { return it.latitude to it.longitude }
        val preferences = userPreferencesRepository.userPreferences.first()
        val latitude = preferences.lastLatitude ?: return null
        val longitude = preferences.lastLongitude ?: return null
        return latitude to longitude
    }

    /**
     * Nama wilayah (mis. "Sleman") untuk koordinat, lewat Geocoder perangkat. `null` bila Geocoder tidak tersedia,
     * offline, atau tidak menemukan alamat — pemanggil menampilkan teks cadangan.
     */
    suspend fun getLocalityName(latitude: Double, longitude: Double): String? {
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
        return address?.let { it.subAdminArea?.removePrefix("Kabupaten ")?.removePrefix("Kota ") ?: it.locality }
    }
}
