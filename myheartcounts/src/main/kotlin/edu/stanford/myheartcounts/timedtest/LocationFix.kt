//
// This source file is part of the My Heart Counts Android open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package edu.stanford.myheartcounts.timedtest

import kotlinx.serialization.Serializable
import org.grovealliance.foundation.InstantSerializer
import java.time.Instant
import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Where the device was at [measuredAt], within [accuracyInMeters] (the radius around the position
 * the device is likely within).
 */
@Serializable
data class LocationFix(
    val latitude: Double,
    val longitude: Double,
    val accuracyInMeters: Double,
    @Serializable(with = InstantSerializer::class)
    val measuredAt: Instant,
) {

    /**
     * The distance to [other] along the earth's surface, in meters.
     */
    fun distanceTo(other: LocationFix): Double {
        val latitudeDelta = Math.toRadians(other.latitude - latitude)
        val longitudeDelta = Math.toRadians(other.longitude - longitude)
        val haversine = sin(latitudeDelta / 2).pow(2) +
            cos(Math.toRadians(latitude)) * cos(Math.toRadians(other.latitude)) * sin(longitudeDelta / 2).pow(2)
        return 2 * EARTH_RADIUS_IN_METERS * asin(sqrt(haversine))
    }

    private companion object {
        const val EARTH_RADIUS_IN_METERS = 6_371_008.8
    }
}
