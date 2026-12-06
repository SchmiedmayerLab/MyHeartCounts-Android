//
// This source file is part of the My Heart Counts Android open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package edu.stanford.myheartcounts.timedtest

import kotlinx.serialization.Serializable
import org.grovealliance.foundation.InstantSerializer
import org.grovealliance.foundation.UUIDSerializer
import org.grovealliance.studydefinition.TimedWalkingTestConfiguration
import java.time.Instant
import java.util.UUID

/**
 * A timed test in progress, with everything needed to continue it after the app was closed.
 *
 * @property completion the scheduled task the test still has to complete
 * @property heightInCm the participant's height when the test started
 * @property counterSession the [StepCounter.session] the step readings belong to
 * @property savedAt when the readings were last known to be current
 * @property firstReading the step counter's total when the test started, once known
 * @property lastReading the step counter's latest total within the test, once known
 * @property gpsTrack the distance measured along the device's location, once a test measured with
 * [TimedTestDistanceMethod.Gps] has a usable position
 */
@Serializable
data class ActiveTimedTest(
    @Serializable(with = UUIDSerializer::class)
    val id: UUID,
    val test: TimedWalkingTestConfiguration,
    val completion: TimedTestCompletion,
    @Serializable(with = InstantSerializer::class)
    val start: Instant,
    val distanceMethod: TimedTestDistanceMethod,
    val heightInCm: Double,
    val counterSession: Int,
    @Serializable(with = InstantSerializer::class)
    val savedAt: Instant,
    val firstReading: Long? = null,
    val lastReading: Long? = null,
    val gpsTrack: GpsTrack? = null,
) {
    /**
     * When the test is over.
     */
    val end: Instant get() = start.plus(test.duration)

    /**
     * The steps taken so far.
     */
    val steps: Int get() = if (firstReading == null || lastReading == null) 0 else (lastReading - firstReading).toInt()

    /**
     * This test after [reading], which only counts when it was taken before the test's end.
     */
    fun with(reading: StepReading): ActiveTimedTest = if (reading.measuredAt > end) {
        this
    } else {
        copy(
            firstReading = firstReading ?: reading.total,
            lastReading = reading.total,
        )
    }
}
