//
// This source file is part of the My Heart Counts Android open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package edu.stanford.myheartcounts.timedtest

import org.grovealliance.studydefinition.TimedWalkingTestConfiguration
import java.time.Instant
import java.util.UUID

/**
 * Timed tests in progress for tests, with placeholder values for every property a test leaves out.
 */
object ActiveTimedTestFixtures {

    /**
     * An [ActiveTimedTest] with the given properties.
     */
    @Suppress("LongParameterList")
    fun create(
        id: UUID = UUID.fromString("7f1d4f0e-52f5-4d0c-9d53-0a6f0f1c2b3a"),
        test: TimedWalkingTestConfiguration = TimedTestResultFixtures.sixMinuteWalk,
        completion: TimedTestCompletion = TimedTestCompletion.NextMatchingTask,
        start: Instant = Instant.parse("2026-01-01T09:00:00Z"),
        distanceMethod: TimedTestDistanceMethod = TimedTestDistanceMethod.Steps,
        heightInCm: Double = 170.0,
        counterSession: Int = 1,
        savedAt: Instant = start,
        firstReading: Long? = null,
        lastReading: Long? = null,
        gpsTrack: GpsTrack? = null,
    ): ActiveTimedTest = ActiveTimedTest(
        id = id,
        test = test,
        completion = completion,
        start = start,
        distanceMethod = distanceMethod,
        heightInCm = heightInCm,
        counterSession = counterSession,
        savedAt = savedAt,
        firstReading = firstReading,
        lastReading = lastReading,
        gpsTrack = gpsTrack,
    )
}
