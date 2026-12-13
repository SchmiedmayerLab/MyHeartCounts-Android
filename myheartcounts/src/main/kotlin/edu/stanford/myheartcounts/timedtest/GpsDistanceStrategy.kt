//
// This source file is part of the My Heart Counts Android open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package edu.stanford.myheartcounts.timedtest

import android.Manifest
import edu.stanford.myheartcounts.featureflag.FeatureFlag
import edu.stanford.myheartcounts.featureflag.FeatureFlags
import edu.stanford.myheartcounts.notification.PermissionChecker
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import java.time.Duration

/**
 * Measures the distance along the device's positions, while the
 * [FeatureFlag.GpsWalkTestDistance] flag is on.
 *
 * Positions less accurate than 20 meters are left out, and a step only counts once it is longer than
 * the accuracies of both its ends together, so that a device standing still adds no more than its
 * positions disagree by. The distance is only reliable when usable positions cover the whole test,
 * up to 30 seconds at its start and end, without a gap of more than 30 seconds; otherwise there is
 * none. The uncovered stretches at the start and end are estimated at the pace in between.
 */
class GpsDistanceStrategy(
    private val tracker: LocationTracker,
    private val permissionChecker: PermissionChecker,
    private val featureFlags: FeatureFlags,
) : TimedTestDistanceStrategy {

    override val method = TimedTestDistanceMethod.Gps

    override val isEnabled: Boolean
        get() = featureFlags.isEnabled(flag = FeatureFlag.GpsWalkTestDistance) && tracker.isAvailable

    override val missingPermissions: List<String>
        get() = if (permissionChecker.isPermissionGranted(permission = Manifest.permission.ACCESS_FINE_LOCATION)) {
            emptyList()
        } else {
            // Precise location can only be requested together with approximate location.
            listOf(Manifest.permission.ACCESS_COARSE_LOCATION, Manifest.permission.ACCESS_FINE_LOCATION)
        }

    override suspend fun measure(test: MutableStateFlow<ActiveTimedTest>) {
        tracker.fixes.collect { fix ->
            test.update {
                it.copy(
                    gpsTrack = track(
                        test = it,
                        fix = fix,
                    ),
                )
            }
        }
    }

    override fun distanceInMeters(test: ActiveTimedTest): Double? {
        val track = test.gpsTrack ?: return null
        val coversTest = track.firstFixAt <= test.start.plus(MAX_GAP) && track.lastFixAt >= test.end.minus(MAX_GAP)
        val covered = Duration.between(track.firstFixAt, track.lastFixAt)
        if (!coversTest || track.hasGap || covered.isZero) return null
        // The first position often takes a while to arrive, so what was covered is scaled to the
        // whole test rather than leaving its start out.
        return track.distanceInMeters * Duration.between(test.start, test.end).toMillis() / covered.toMillis()
    }

    /**
     * [test]'s track after [fix], which only counts when it is accurate enough and within the test.
     */
    private fun track(test: ActiveTimedTest, fix: LocationFix): GpsTrack? {
        val track = test.gpsTrack
        val isUsable = fix.accuracyInMeters <= MAX_ACCURACY_IN_METERS && fix.measuredAt in test.start..test.end
        return when {
            !isUsable -> track
            track == null -> GpsTrack(
                distanceInMeters = 0.0,
                anchor = fix,
                firstFixAt = fix.measuredAt,
                lastFixAt = fix.measuredAt,
                hasGap = false,
            )
            else -> {
                val segment = track.anchor.distanceTo(other = fix)
                // Either end may be off by its accuracy, in opposite directions.
                val hasMoved = segment > track.anchor.accuracyInMeters + fix.accuracyInMeters
                track.copy(
                    distanceInMeters = track.distanceInMeters + if (hasMoved) segment else 0.0,
                    anchor = if (hasMoved) fix else track.anchor,
                    lastFixAt = fix.measuredAt,
                    hasGap = track.hasGap || Duration.between(track.lastFixAt, fix.measuredAt) > MAX_GAP,
                )
            }
        }
    }

    private companion object {
        const val MAX_ACCURACY_IN_METERS = 20.0
        val MAX_GAP: Duration = Duration.ofSeconds(30)
    }
}
