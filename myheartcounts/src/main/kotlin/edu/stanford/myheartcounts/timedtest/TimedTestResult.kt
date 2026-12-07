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
 * What a participant achieved in a timed walking or running test.
 *
 * @property distanceInMeters the distance covered
 * @property distanceMethod how the distance was determined, or `null` when the result doesn't say
 */
@Serializable
data class TimedTestResult(
    @Serializable(with = UUIDSerializer::class)
    val id: UUID,
    val test: TimedWalkingTestConfiguration,
    @Serializable(with = InstantSerializer::class)
    val start: Instant,
    @Serializable(with = InstantSerializer::class)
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
