//
// This source file is part of the My Heart Counts Android open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package edu.stanford.myheartcounts.timedtest

import org.grovealliance.studydefinition.TimedWalkingTestConfiguration
import org.grovealliance.studydefinition.fixtures.TimedWalkingTestConfigurationFixtures
import java.time.Duration
import java.time.Instant
import java.util.UUID

/**
 * Timed test results for tests, with placeholder values for every property a test leaves out.
 */
object TimedTestResultFixtures {

    /**
     * The six-minute walk test.
     */
    val sixMinuteWalk = TimedWalkingTestConfigurationFixtures.create(
        duration = Duration.ofMinutes(6),
        kind = TimedWalkingTestConfiguration.Kind.WALKING,
    )

    /**
     * The twelve-minute run test.
     */
    val twelveMinuteRun = TimedWalkingTestConfigurationFixtures.create(
        duration = Duration.ofMinutes(12),
        kind = TimedWalkingTestConfiguration.Kind.RUNNING,
    )

    /**
     * A [TimedTestResult] with the given properties.
     */
    @Suppress("LongParameterList")
    fun create(
        id: UUID = UUID.fromString("7f1d4f0e-52f5-4d0c-9d53-0a6f0f1c2b3a"),
        test: TimedWalkingTestConfiguration = sixMinuteWalk,
        start: Instant = Instant.parse("2026-01-01T09:00:00Z"),
        end: Instant = start.plus(test.duration),
        steps: Int = 624,
        distanceInMeters: Double = 482.5,
        distanceMethod: TimedTestDistanceMethod? = TimedTestDistanceMethod.Steps,
    ): TimedTestResult = TimedTestResult(
        id = id,
        test = test,
        start = start,
        end = end,
        steps = steps,
        distanceInMeters = distanceInMeters,
        distanceMethod = distanceMethod,
    )
}
