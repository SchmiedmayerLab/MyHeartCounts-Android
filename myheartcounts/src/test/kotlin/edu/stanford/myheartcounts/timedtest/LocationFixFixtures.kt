//
// This source file is part of the My Heart Counts Android open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package edu.stanford.myheartcounts.timedtest

import java.time.Instant

/**
 * Device positions for tests, with placeholder values for every property a test leaves out.
 */
object LocationFixFixtures {

    /**
     * The meters a step of 0.00001 degrees of latitude covers, about 1.11 meters.
     */
    const val METERS_PER_LATITUDE_STEP = 1.112

    /**
     * A [LocationFix] with the given properties, by default on the Stanford campus.
     */
    fun create(
        latitude: Double = 37.4275,
        longitude: Double = -122.1697,
        accuracyInMeters: Double = 5.0,
        measuredAt: Instant = Instant.parse("2026-01-01T09:00:00Z"),
    ): LocationFix = LocationFix(
        latitude = latitude,
        longitude = longitude,
        accuracyInMeters = accuracyInMeters,
        measuredAt = measuredAt,
    )
}
