package com.example.data

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Address
import android.location.Geocoder
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Build
import android.os.Looper
import androidx.core.content.ContextCompat
import com.example.model.LocationSource
import com.example.model.UserLocation
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.util.Locale
import kotlin.coroutines.resume

class LocationService(private val context: Context) {

    private val fusedClient: FusedLocationProviderClient =
        LocationServices.getFusedLocationProviderClient(context)

    fun hasLocationPermission(): Boolean {
        val fine = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION,
        ) == PackageManager.PERMISSION_GRANTED
        val coarse = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION,
        ) == PackageManager.PERMISSION_GRANTED
        return fine || coarse
    }

    fun isLocationEnabled(): Boolean {
        val manager = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
            ?: return false
        return manager.isProviderEnabled(LocationManager.GPS_PROVIDER) ||
            manager.isProviderEnabled(LocationManager.NETWORK_PROVIDER)
    }

    @SuppressLint("MissingPermission")
    suspend fun fetchCurrentGpsLocation(): UserLocation? {
        if (!hasLocationPermission()) return null

        // 1. Try fresh high-accuracy fix via FusedLocationProviderClient
        val freshFused = withTimeoutOrNull(9_000L) {
            fetchFusedCurrentLocation()
        }
        if (freshFused != null) {
            return toUserLocation(freshFused, LocationSource.GPS_LIVE)
        }

        // 2. Try native LocationManager single update (works even if Play Services GPS is unavailable)
        val nativeFresh = withTimeoutOrNull(7_000L) {
            fetchNativeSingleUpdate()
        }
        if (nativeFresh != null) {
            return toUserLocation(nativeFresh, LocationSource.GPS_LIVE)
        }

        // 3. Fallback to best last known location
        val lastFused = withTimeoutOrNull(3_000L) {
            fetchFusedLastLocation()
        }
        val lastNative = fetchNativeLastKnown()
        val bestLast = listOfNotNull(lastFused, lastNative)
            .maxByOrNull { it.time }

        return bestLast?.let { toUserLocation(it, LocationSource.GPS_LAST_KNOWN) }
    }

    @SuppressLint("MissingPermission")
    private suspend fun fetchFusedCurrentLocation(): Location? =
        suspendCancellableCoroutine { cont ->
            try {
                val cts = CancellationTokenSource()
                cont.invokeOnCancellation { cts.cancel() }
                val priority = if (ContextCompat.checkSelfPermission(
                        context,
                        Manifest.permission.ACCESS_FINE_LOCATION,
                    ) == PackageManager.PERMISSION_GRANTED
                ) {
                    Priority.PRIORITY_HIGH_ACCURACY
                } else {
                    Priority.PRIORITY_BALANCED_POWER_ACCURACY
                }
                fusedClient.getCurrentLocation(priority, cts.token)
                    .addOnSuccessListener { loc ->
                        if (cont.isActive) cont.resume(loc)
                    }
                    .addOnFailureListener {
                        if (cont.isActive) cont.resume(null)
                    }
            } catch (_: Exception) {
                if (cont.isActive) cont.resume(null)
            }
        }

    @SuppressLint("MissingPermission")
    private suspend fun fetchFusedLastLocation(): Location? =
        suspendCancellableCoroutine { cont ->
            try {
                fusedClient.lastLocation
                    .addOnSuccessListener { loc ->
                        if (cont.isActive) cont.resume(loc)
                    }
                    .addOnFailureListener {
                        if (cont.isActive) cont.resume(null)
                    }
            } catch (_: Exception) {
                if (cont.isActive) cont.resume(null)
            }
        }

    @SuppressLint("MissingPermission")
    private suspend fun fetchNativeSingleUpdate(): Location? =
        suspendCancellableCoroutine { cont ->
            val manager = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
            if (manager == null) {
                cont.resume(null)
                return@suspendCancellableCoroutine
            }

            val provider = when {
                manager.isProviderEnabled(LocationManager.GPS_PROVIDER) -> LocationManager.GPS_PROVIDER
                manager.isProviderEnabled(LocationManager.NETWORK_PROVIDER) -> LocationManager.NETWORK_PROVIDER
                else -> {
                    cont.resume(null)
                    return@suspendCancellableCoroutine
                }
            }

            val listener = object : LocationListener {
                override fun onLocationChanged(location: Location) {
                    try {
                        manager.removeUpdates(this)
                    } catch (_: Exception) {
                    }
                    if (cont.isActive) cont.resume(location)
                }

                override fun onProviderDisabled(provider: String) {}
                override fun onProviderEnabled(provider: String) {}
            }

            cont.invokeOnCancellation {
                try {
                    manager.removeUpdates(listener)
                } catch (_: Exception) {
                }
            }

            try {
                manager.requestLocationUpdates(
                    provider,
                    0L,
                    0f,
                    listener,
                    Looper.getMainLooper(),
                )
            } catch (_: Exception) {
                if (cont.isActive) cont.resume(null)
            }
        }

    @SuppressLint("MissingPermission")
    private fun fetchNativeLastKnown(): Location? {
        val manager = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
            ?: return null
        val providers = listOf(
            LocationManager.GPS_PROVIDER,
            LocationManager.NETWORK_PROVIDER,
            LocationManager.PASSIVE_PROVIDER,
        )
        return providers.mapNotNull { provider ->
            try {
                manager.getLastKnownLocation(provider)
            } catch (_: Exception) {
                null
            }
        }.maxByOrNull { it.time }
    }

    private suspend fun toUserLocation(location: Location, source: LocationSource): UserLocation {
        val geo = reverseGeocodeArabic(location.latitude, location.longitude)
        val city = geo?.city
        val region = geo?.region.orEmpty()
        val countryCode = geo?.countryCode.orEmpty()

        val finalCity: String
        val finalCountryCode: String
        val finalRegion: String

        if (!city.isNullOrBlank()) {
            finalCity = city
            finalCountryCode = countryCode
            finalRegion = region
        } else {
            val nearest = WorldCities.findNearest(location.latitude, location.longitude)
            val distKm = nearest?.let {
                PrayerCalculator.distanceToPointKm(
                    location.latitude,
                    location.longitude,
                    it.latitude,
                    it.longitude,
                )
            } ?: Double.MAX_VALUE
            if (nearest != null && distKm < 180) {
                finalCity = nearest.nameAr
                finalCountryCode = nearest.countryCode
                finalRegion = nearest.countryNameAr
            } else {
                finalCity = PrayerCalculator.formatCoordinates(location.latitude, location.longitude, decimals = 2)
                finalCountryCode = countryCode
                finalRegion = region
            }
        }

        return UserLocation(
            latitude = location.latitude,
            longitude = location.longitude,
            cityName = finalCity,
            regionName = finalRegion,
            countryCode = finalCountryCode,
            accuracyMeters = if (location.hasAccuracy()) location.accuracy else null,
            source = source,
            updatedAtMillis = System.currentTimeMillis(),
        )
    }

    private data class GeoResult(
        val city: String,
        val region: String,
        val countryCode: String,
    )

    private suspend fun reverseGeocodeArabic(lat: Double, lng: Double): GeoResult? =
        withContext(Dispatchers.IO) {
            if (!Geocoder.isPresent()) return@withContext null
            try {
                val geocoder = Geocoder(context, Locale("ar"))
                val address: Address? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    suspendCancellableCoroutine { cont ->
                        geocoder.getFromLocation(lat, lng, 1) { list ->
                            if (cont.isActive) cont.resume(list.firstOrNull())
                        }
                    }
                } else {
                    @Suppress("DEPRECATION")
                    geocoder.getFromLocation(lat, lng, 1)?.firstOrNull()
                }
                if (address == null) return@withContext null
                val locality = address.locality
                    ?: address.subAdminArea
                    ?: address.adminArea
                    ?: address.countryName
                    ?: return@withContext null
                val region = address.countryName
                    ?: address.adminArea?.takeIf { it != locality }
                    ?: ""
                GeoResult(
                    city = locality,
                    region = region,
                    countryCode = address.countryCode.orEmpty(),
                )
            } catch (_: Exception) {
                null
            }
        }
}
