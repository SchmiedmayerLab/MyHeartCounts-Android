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

/**
 * The distance a timed test covered according to the device's location, as measured so far. Only
 * the distance is kept, besides the latest position it is measured from.
 *
 * @property distanceInMeters the distance covered so far
 * @property anchor the position the next distance is measured from
 * @property firstFixAt when the first usable position was measured
 * @property lastFixAt when the latest usable position was measured
 * @property hasGap whether the positions stopped arriving for a while, so part of the distance is
 * unknown
 */
@Serializable
data class GpsTrack(
    val distanceInMeters: Double,
    val anchor: LocationFix,
    @Serializable(with = InstantSerializer::class)
    val firstFixAt: Instant,
    @Serializable(with = InstantSerializer::class)
    val lastFixAt: Instant,
    val hasGap: Boolean,
)
