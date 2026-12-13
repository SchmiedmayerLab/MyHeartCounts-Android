//
// This source file is part of the My Heart Counts Android open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package edu.stanford.myheartcounts.timedtest

import android.Manifest
import com.google.common.truth.Truth.assertThat
import edu.stanford.myheartcounts.featureflag.FakeFeatureFlags
import edu.stanford.myheartcounts.featureflag.FeatureFlag
import edu.stanford.myheartcounts.notification.FakePermissionChecker
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Test
import java.time.Instant

@OptIn(ExperimentalCoroutinesApi::class)
class GpsDistanceStrategyTest {

    private val start = Instant.parse("2026-01-01T09:00:00Z")
    private val permissionChecker = FakePermissionChecker()
    private val tracker = FakeLocationTracker()
    private val featureFlags = FakeFeatureFlags().apply {
        setEnabled(
            flag = FeatureFlag.GpsWalkTestDistance,
            enabled = true,
        )
    }
    private val strategy = GpsDistanceStrategy(
        tracker = tracker,
        permissionChecker = permissionChecker,
        featureFlags = featureFlags,
    )

    @Test
    fun `adds up the distance walked`() = runTest(UnconfinedTestDispatcher()) {
        // when
        val test = measure {
            for (index in 0..36) report(secondsIn = index * 10L, latitudeSteps = index * 10)
        }

        // then
        assertThat(strategy.distanceInMeters(test = test))
            .isWithin(1.0)
            .of(360 * LocationFixFixtures.METERS_PER_LATITUDE_STEP)
    }

    @Test
    fun `adds nothing while the device stands still`() = runTest(UnconfinedTestDispatcher()) {
        // when
        val test = measure {
            for (index in 0..72) report(secondsIn = index * 5L, latitudeSteps = if (index % 2 == 0) 0 else 2)
        }

        // then
        assertThat(strategy.distanceInMeters(test = test)).isEqualTo(0.0)
    }

    @Test
    fun `adds nothing while positions of a device standing still disagree by less than their accuracies`() =
        runTest(UnconfinedTestDispatcher()) {
            // when
            val test = measure {
                // About 8 meters apart, each accurate to 5 meters, every second.
                for (index in 0..360) report(secondsIn = index.toLong(), latitudeSteps = if (index % 2 == 0) 0 else 7)
            }

            // then
            assertThat(strategy.distanceInMeters(test = test)).isEqualTo(0.0)
        }

    @Test
    fun `estimates the start before the first position at the pace after it`() = runTest(UnconfinedTestDispatcher()) {
        // when
        val test = measure {
            for (index in 2..36) report(secondsIn = index * 10L, latitudeSteps = index * 10)
        }

        // then
        assertThat(strategy.distanceInMeters(test = test))
            .isWithin(1.0)
            .of(360 * LocationFixFixtures.METERS_PER_LATITUDE_STEP)
    }

    @Test
    fun `leaves out inaccurate positions`() = runTest(UnconfinedTestDispatcher()) {
        // when
        val test = measure {
            for (index in 0..36) report(secondsIn = index * 10L, latitudeSteps = 0)
            report(
                secondsIn = 185,
                latitudeSteps = 1_000,
                accuracyInMeters = 50.0,
            )
        }

        // then
        assertThat(strategy.distanceInMeters(test = test)).isEqualTo(0.0)
    }

    @Test
    fun `has no distance when the positions stopped for a while`() = runTest(UnconfinedTestDispatcher()) {
        // when
        val test = measure {
            for (index in 0..12) report(secondsIn = index * 10L, latitudeSteps = index * 10)
            for (index in 20..36) report(secondsIn = index * 10L, latitudeSteps = index * 10)
        }

        // then
        assertThat(strategy.distanceInMeters(test = test)).isNull()
    }

    @Test
    fun `has no distance when the first position came late`() = runTest(UnconfinedTestDispatcher()) {
        // when
        val test = measure {
            for (index in 6..36) report(secondsIn = index * 10L, latitudeSteps = index * 10)
        }

        // then
        assertThat(strategy.distanceInMeters(test = test)).isNull()
    }

    @Test
    fun `is only enabled while its flag is on`() {
        // when
        val enabled = strategy.isEnabled
        featureFlags.setEnabled(
            flag = FeatureFlag.GpsWalkTestDistance,
            enabled = false,
        )

        // then
        assertThat(enabled).isTrue()
        assertThat(strategy.isEnabled).isFalse()
    }

    @Test
    fun `asks for precise and approximate location together`() {
        // given
        permissionChecker.setGranted(
            permission = Manifest.permission.ACCESS_FINE_LOCATION,
            isGranted = false,
        )

        // when
        val permissions = strategy.missingPermissions

        // then
        assertThat(permissions).containsExactly(
            Manifest.permission.ACCESS_COARSE_LOCATION,
            Manifest.permission.ACCESS_FINE_LOCATION,
        )
    }

    /**
     * Measures a six-minute walk starting at [start] while [reports] reports the positions.
     */
    private fun TestScope.measure(reports: () -> Unit): ActiveTimedTest {
        val test = MutableStateFlow(
            ActiveTimedTestFixtures.create(
                start = start,
                distanceMethod = TimedTestDistanceMethod.Gps,
            ),
        )
        val measuring = backgroundScope.launch { strategy.measure(test = test) }
        reports()
        measuring.cancel()
        return test.value
    }

    private fun report(
        secondsIn: Long,
        latitudeSteps: Int,
        accuracyInMeters: Double = 5.0,
    ) = tracker.setFix(
        fix = LocationFixFixtures.create(
            latitude = 37.4275 + latitudeSteps * LATITUDE_STEP,
            accuracyInMeters = accuracyInMeters,
            measuredAt = start.plusSeconds(secondsIn),
        ),
    )

    private companion object {
        const val LATITUDE_STEP = 0.00001
    }
}
