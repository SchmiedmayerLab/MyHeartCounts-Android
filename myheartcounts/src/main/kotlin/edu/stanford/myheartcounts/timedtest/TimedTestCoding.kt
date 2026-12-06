//
// This source file is part of the My Heart Counts Android open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package edu.stanford.myheartcounts.timedtest

import org.grovealliance.studydefinition.TimedWalkingTestConfiguration

/**
 * The codes a timed test result is stored with. They are part of the shared dataset's contract and
 * must not change.
 */
object TimedTestCoding {
    /**
     * The sample type naming the collection that holds the results.
     */
    const val SAMPLE_TYPE = "MHCHealthObservationTimedWalkingTestResultIdentifier"

    /**
     * The code system of [TimedTestDistanceMethod.code].
     */
    const val DISTANCE_METHOD_SYSTEM = "https://myheartcounts.stanford.edu/fhir/CodeSystem/timed-test-distance-method"

    /**
     * The code of every result.
     */
    const val PEDOMETER_PANEL = "55413-9"

    /**
     * The code a six-minute walk result carries in addition.
     */
    const val SIX_MINUTE_WALK_PROTOCOL = "62619-2"

    /**
     * The code of the measurement naming the activity of a test.
     */
    const val EXERCISE_ACTIVITY = "73985-4"

    /**
     * The answer to [EXERCISE_ACTIVITY] for each kind of test.
     */
    val ACTIVITY_CODES = mapOf(
        TimedWalkingTestConfiguration.Kind.WALKING to "LA11834-1",
        TimedWalkingTestConfiguration.Kind.RUNNING to "LA11836-6",
    )

    /**
     * A measurement within a result.
     *
     * @property loinc the code of what was measured
     * @property ucum the code of the unit it is stored in
     * @property unit the readable name of that unit
     * @property legacyUnit the unit's name in results stored without a unit code
     */
    enum class Measurement(
        val loinc: String,
        val ucum: String,
        val unit: String,
        val legacyUnit: String,
    ) {
        SixMinuteDistance(
            loinc = "64098-7",
            ucum = "m",
            unit = "m",
            legacyUnit = "m",
        ),
        Steps(
            loinc = "55423-8",
            ucum = "{steps}",
            unit = "steps",
            legacyUnit = "count",
        ),
        Distance(
            loinc = "55430-3",
            ucum = "m",
            unit = "m",
            legacyUnit = "m",
        ),
        Duration(
            loinc = "55411-3",
            ucum = "min",
            unit = "min",
            legacyUnit = "min",
        ),
    }
}
