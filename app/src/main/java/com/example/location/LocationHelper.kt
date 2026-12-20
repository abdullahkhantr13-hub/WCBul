package com.example.location

import android.annotation.SuppressLint
import android.content.Context
import android.location.Location
import android.location.LocationManager
import android.os.Build
import android.os.SystemClock
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.coroutines.resume

class LocationHelper(context: Context) {
    private val appContext = context.applicationContext
    private val fusedClient = LocationServices.getFusedLocationProviderClient(appContext)

    fun isLocationServicesEnabled(): Boolean {
        return try {
            val lm = appContext.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
                ?: return false
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                lm.isLocationEnabled
            } else {
                lm.isProviderEnabled(LocationManager.GPS_PROVIDER) ||
                    lm.isProviderEnabled(LocationManager.NETWORK_PROVIDER)
            }
        } catch (_: Exception) {
            true
        }
    }

    @Volatile
    private var cachedLocation: Location? = null

    @Volatile
    private var cachedAtElapsedMs: Long = 0L

    @Volatile
    private var lastRequestAttemptElapsedMs: Long = 0L

    @SuppressLint("MissingPermission")
    suspend fun getBestCurrentLocation(forceFresh: Boolean = false): Location? {
        val nowElapsed = SystemClock.elapsedRealtime()
        val nowWall = System.currentTimeMillis()

        // 1. Return recent in-memory fix when within TTL to avoid waking GPS.
        val existingCache = cachedLocation
        if (!forceFresh && existingCache != null && (nowElapsed - cachedAtElapsedMs) < LOCATION_CACHE_TTL_MS) {
            return existingCache
        }

        // 2. Check fused last-known fix if fresh and reasonably accurate.
        val lastKnown = getLastKnownLocation()
        if (!forceFresh && lastKnown != null) {
            val ageMs = nowWall - lastKnown.time
            val accurateEnough = !lastKnown.hasAccuracy() || lastKnown.accuracy <= MAX_ACCEPTABLE_ACCURACY_METERS
            if (ageMs in 0..LOCATION_CACHE_TTL_MS && accurateEnough) {
                storeCache(lastKnown, nowElapsed)
                return lastKnown
            }
        }

        // 3. Throttle back-to-back active GPS requests.
        if (!forceFresh && existingCache != null && (nowElapsed - lastRequestAttemptElapsedMs) < MIN_REQUEST_INTERVAL_MS) {
            return existingCache
        }

        // 4. Request a single balanced-power fix with a strict timeout.
        lastRequestAttemptElapsedMs = nowElapsed
        val fresh = withTimeoutOrNull(FRESH_LOCATION_TIMEOUT_MS) {
            getFreshLocation()
        }
        if (fresh != null) {
            storeCache(fresh, SystemClock.elapsedRealtime())
            return fresh
        }

        // 5. Fallback to last known or previous cached fix if fresh fix timed out.
        if (lastKnown != null) {
            storeCache(lastKnown, SystemClock.elapsedRealtime())
            return lastKnown
        }
        return existingCache
    }

    private fun storeCache(location: Location, elapsedMs: Long) {
        cachedLocation = location
        cachedAtElapsedMs = elapsedMs
    }

    @SuppressLint("MissingPermission")
    private suspend fun getFreshLocation(): Location? = suspendCancellableCoroutine { cont ->
        val tokenSource = CancellationTokenSource()
        cont.invokeOnCancellation { tokenSource.cancel() }
        try {
            fusedClient.getCurrentLocation(Priority.PRIORITY_BALANCED_POWER_ACCURACY, tokenSource.token)
                .addOnSuccessListener { location ->
                    if (cont.isActive) cont.resume(location)
                }
                .addOnFailureListener {
                    if (cont.isActive) cont.resume(null)
                }
        } catch (_: SecurityException) {
            if (cont.isActive) cont.resume(null)
        }
    }

    @SuppressLint("MissingPermission")
    private suspend fun getLastKnownLocation(): Location? = suspendCancellableCoroutine { cont ->
        try {
            fusedClient.lastLocation
                .addOnSuccessListener { location ->
                    if (cont.isActive) cont.resume(location)
                }
                .addOnFailureListener {
                    if (cont.isActive) cont.resume(null)
                }
        } catch (_: SecurityException) {
            if (cont.isActive) cont.resume(null)
        }
    }

    companion object {
        const val LOCATION_CACHE_TTL_MS = 120_000L // 2 minutes
        const val MIN_REQUEST_INTERVAL_MS = 15_000L // 15 seconds cooldown
        const val FRESH_LOCATION_TIMEOUT_MS = 8_000L // 8 seconds max GPS wake
        const val MAX_ACCEPTABLE_ACCURACY_METERS = 150f

        fun distanceMetersBetween(
            lat1: Double,
            lon1: Double,
            lat2: Double,
            lon2: Double
        ): Float {
            val results = FloatArray(1)
            Location.distanceBetween(lat1, lon1, lat2, lon2, results)
            return results[0]
        }

        fun shouldSkipRefresh(
            newLat: Double,
            newLon: Double,
            lastLat: Double?,
            lastLon: Double?,
            minMeters: Float = 35f
        ): Boolean {
            if (lastLat == null || lastLon == null) return false
            return distanceMetersBetween(newLat, newLon, lastLat, lastLon) < minMeters
        }
    }
}

