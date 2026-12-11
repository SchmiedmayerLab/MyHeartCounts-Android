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
 * What a participant achieved in a timed walking or running test.
 *
 * @property distanceInMeters the distance covered
 * @property distanceMethod how the distance was determined, or `null` when the result doesn't say
 */
data class TimedTestResult(
    val id: UUID,
    val test: TimedWalkingTestConfiguration,
    val start: Instant,
    val end: Instant,
    val steps: Int,
    val distanceInMeters: Double,
    val distanceMethod: TimedTestDistanceMethod?,
)

/**
 * How the distance of a timed test is determined.
 *
 * @property code the stable code naming the method in stored results
 */
enum class TimedTestDistanceMethod(val code: String) {
    /**
     * Estimated from the steps taken and the participant's stride length.
     */
    Steps(code = "steps"),

    /**
     * Measured along the participant's location.
     */
    Gps(code = "gps"),
}
