package com.blooddonation.donor.util

import android.annotation.SuppressLint
import android.content.Context
import android.location.Location
import android.location.LocationManager
import androidx.core.content.ContextCompat
import androidx.core.location.LocationManagerCompat
import androidx.core.os.CancellationSignal
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.coroutines.resume

/** Current GPS position (latitude to longitude), or null if GPS is off, no fix in 15 s, or no permission. */
@SuppressLint("MissingPermission") // callers ask for ACCESS_FINE_LOCATION / ACCESS_COARSE_LOCATION first
suspend fun Context.currentLocation(): Pair<Double, Double>? {
    val manager = getSystemService(Context.LOCATION_SERVICE) as LocationManager
    for (provider in listOf(LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER)) {
        if (!manager.isProviderEnabled(provider)) continue
        val location = withTimeoutOrNull(15_000) {
            suspendCancellableCoroutine<Location?> { cont ->
                val signal = CancellationSignal()
                cont.invokeOnCancellation { signal.cancel() }
                LocationManagerCompat.getCurrentLocation(manager, provider, signal, ContextCompat.getMainExecutor(this@currentLocation)) {
                    cont.resume(it)
                }
            }
        }
        if (location != null) return location.latitude to location.longitude
    }
    return null
}