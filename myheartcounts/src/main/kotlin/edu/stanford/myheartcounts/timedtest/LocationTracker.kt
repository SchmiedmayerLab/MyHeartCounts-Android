//
// This source file is part of the My Heart Counts Android open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package edu.stanford.myheartcounts.timedtest

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import android.os.Looper
import android.os.SystemClock
import androidx.core.content.ContextCompat
import androidx.core.location.LocationListenerCompat
import androidx.core.location.LocationManagerCompat
import androidx.core.location.LocationRequestCompat
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import org.grovealliance.core.foundation.TimeProvider
import org.grovealliance.core.logging.groveLogger

/**
 * The device's satellite positioning. Reading it needs the precise location permission.
 */
interface LocationTracker {

    /**
     * Whether the device can determine its position by satellite right now: it has GPS, and location
     * is switched on.
     */
    val isAvailable: Boolean

    /**
     * The device's positions as they are measured, about once a second. Emits nothing without the
     * precise location permission.
     */
    val fixes: Flow<LocationFix>
}

/**
 * [LocationTracker] backed by the device's GPS provider.
 */
class LocationTrackerImpl(
    private val context: Context,
    private val timeProvider: TimeProvider,
) : LocationTracker {
    private val logger by groveLogger()
    private val locationManager by lazy { context.getSystemService(LocationManager::class.java) }

    override val isAvailable: Boolean
        get() = LocationManagerCompat.isLocationEnabled(locationManager) &&
            locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER)

    override val fixes: Flow<LocationFix> = callbackFlow {
        val listener = LocationListenerCompat { location -> fix(location = location)?.let { trySend(it) } }
        val isGranted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION,
        ) == PackageManager.PERMISSION_GRANTED
        // The permission can be revoked at any moment, so the calls may still be refused.
        try {
            if (isGranted && isAvailable) {
                LocationManagerCompat.requestLocationUpdates(
                    locationManager,
                    LocationManager.GPS_PROVIDER,
                    LocationRequestCompat.Builder(UPDATE_INTERVAL_MILLIS)
                        .setQuality(LocationRequestCompat.QUALITY_HIGH_ACCURACY)
                        .build(),
                    listener,
                    Looper.getMainLooper(),
                )
            }
        } catch (exception: SecurityException) {
            logger.w(exception) { "The location cannot be read." }
        }
        awaitClose {
            try {
                LocationManagerCompat.removeUpdates(locationManager, listener)
            } catch (exception: SecurityException) {
                logger.w(exception) { "The location updates cannot be stopped." }
            }
        }
    }

    private fun fix(location: Location): LocationFix? {
        if (!location.hasAccuracy()) return null
        val age = SystemClock.elapsedRealtimeNanos() - location.elapsedRealtimeNanos
        return LocationFix(
            latitude = location.latitude,
            longitude = location.longitude,
            accuracyInMeters = location.accuracy.toDouble(),
            measuredAt = timeProvider.nowInstant().minusNanos(age),
        )
    }

    private companion object {
        const val UPDATE_INTERVAL_MILLIS = 1_000L
    }
}
