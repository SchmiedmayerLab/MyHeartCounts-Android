//
// This source file is part of the My Heart Counts Android open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package edu.stanford.myheartcounts.timedtest

import kotlinx.coroutines.flow.MutableStateFlow
import org.grovealliance.studydefinition.TimedWalkingTestConfiguration

/**
 * Determines the distance covered in a timed test.
 */
interface TimedTestDistanceStrategy {

    /**
     * The method this strategy implements.
     */
    val method: TimedTestDistanceMethod

    /**
     * Whether this strategy may be used on this device at all, given its hardware and settings.
     */
    val isEnabled: Boolean

    /**
     * The permissions this strategy needs that are not granted, all to be requested together.
     */
    val missingPermissions: List<String>

    /**
     * Records in [test] what this strategy measures while the test runs. Suspends until cancelled
     * once the test is over.
     */
    suspend fun measure(test: MutableStateFlow<ActiveTimedTest>)

    /**
     * The distance covered in [test] so far, or `null` when this strategy couldn't measure it
     * reliably.
     */
    fun distanceInMeters(test: ActiveTimedTest): Double?
}

/**
 * Estimates the distance from the steps taken and a step length typical for the participant's
 * height. Always gives a distance, as the steps are counted for every test.
 */
class StepsDistanceStrategy : TimedTestDistanceStrategy {

    override val method = TimedTestDistanceMethod.Steps

    override val isEnabled = true

    override val missingPermissions = emptyList<String>()

    override suspend fun measure(test: MutableStateFlow<ActiveTimedTest>) = Unit

    override fun distanceInMeters(test: ActiveTimedTest): Double {
        val stepLengthPerHeight = when (test.test.kind) {
            TimedWalkingTestConfiguration.Kind.WALKING -> WALKING_STEP_LENGTH_PER_HEIGHT
            TimedWalkingTestConfiguration.Kind.RUNNING -> RUNNING_STEP_LENGTH_PER_HEIGHT
        }
        return test.steps * stepLengthPerHeight * test.heightInCm / CENTIMETERS_PER_METER
    }

    private companion object {
        const val CENTIMETERS_PER_METER = 100

        const val WALKING_STEP_LENGTH_PER_HEIGHT = 0.414

        // Running steps lengthen with speed, so this is a rough average.
        const val RUNNING_STEP_LENGTH_PER_HEIGHT = 0.65
    }
}
