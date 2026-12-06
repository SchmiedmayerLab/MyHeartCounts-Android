//
// This source file is part of the My Heart Counts Android open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package edu.stanford.myheartcounts.timedtest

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
     * The distance covered in [test] so far.
     */
    fun distanceInMeters(test: ActiveTimedTest): Double
}

/**
 * Estimates the distance from the steps taken and a step length typical for the participant's
 * height.
 */
class StepsDistanceStrategy : TimedTestDistanceStrategy {

    override val method = TimedTestDistanceMethod.Steps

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
