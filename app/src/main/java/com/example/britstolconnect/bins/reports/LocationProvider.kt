package com.example.britstolconnect.bins.reports

import android.annotation.SuppressLint
import android.content.Context
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Build
import android.os.Bundle
import android.os.CancellationSignal
import android.os.Looper
import androidx.core.content.ContextCompat
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.coroutines.resume
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

/** A point on the map. */
data class GeoPoint(val latitude: Double, val longitude: Double)

private const val EARTH_RADIUS_METRES = 6_371_000.0

/** Straight-line distance between two points on Earth (the haversine formula). */
fun distanceMetres(from: GeoPoint, to: GeoPoint): Double {
    val lat1 = Math.toRadians(from.latitude)
    val lat2 = Math.toRadians(to.latitude)
    val dLat = lat2 - lat1
    val dLon = Math.toRadians(to.longitude - from.longitude)

    val a = sin(dLat / 2).pow(2) + cos(lat1) * cos(lat2) * sin(dLon / 2).pow(2)
    return 2 * EARTH_RADIUS_METRES * atan2(sqrt(a), sqrt(1 - a))
}

/** "40 m from your address" or "1.5 km from your address". */
fun describeDistance(metres: Double): String =
    if (metres < 1000) "${metres.toInt()} m from your address"
    else "%.1f km from your address".format(metres / 1000)

/**
 * Gets the phone's current position once, using Android's built-in LocationManager
 * (no Google Play services needed). Callers must have location permission first.
 */
class DeviceLocationProvider(private val context: Context) {

    @SuppressLint("MissingPermission") // The screen asks for permission before calling this.
    suspend fun currentLocation(): GeoPoint? {
        val manager = context.getSystemService(LocationManager::class.java) ?: return null
        val provider = listOf(LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER)
            .firstOrNull { manager.isProviderEnabled(it) }
            ?: return null

        // Give the GPS 15 seconds; if it can't get a fix, fall back to the last known position.
        val fresh = withTimeoutOrNull(15_000) { requestSingleFix(manager, provider) }
        val location = fresh ?: manager.getLastKnownLocation(provider)
        return location?.let { GeoPoint(it.latitude, it.longitude) }
    }

    @SuppressLint("MissingPermission")
    private suspend fun requestSingleFix(manager: LocationManager, provider: String): Location? =
        suspendCancellableCoroutine { continuation ->
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                val signal = CancellationSignal()
                continuation.invokeOnCancellation { signal.cancel() }
                manager.getCurrentLocation(provider, signal, ContextCompat.getMainExecutor(context)) { location ->
                    if (continuation.isActive) continuation.resume(location)
                }
            } else {
                // Older Android versions call all four methods, so we must implement every one.
                val listener = object : LocationListener {
                    override fun onLocationChanged(location: Location) {
                        if (continuation.isActive) continuation.resume(location)
                    }

                    @Deprecated("Required on Android 9 and below")
                    override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) = Unit
                    override fun onProviderEnabled(provider: String) = Unit
                    override fun onProviderDisabled(provider: String) = Unit
                }
                continuation.invokeOnCancellation { manager.removeUpdates(listener) }
                @Suppress("DEPRECATION")
                manager.requestSingleUpdate(provider, listener, Looper.getMainLooper())
            }
        }
}
