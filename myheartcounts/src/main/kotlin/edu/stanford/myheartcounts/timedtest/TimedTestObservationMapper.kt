//
// This source file is part of the My Heart Counts Android open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package edu.stanford.myheartcounts.timedtest

import dev.ohs.fhir.model.r4.Code
import dev.ohs.fhir.model.r4.CodeableConcept
import dev.ohs.fhir.model.r4.Coding
import dev.ohs.fhir.model.r4.Decimal
import dev.ohs.fhir.model.r4.Enumeration
import dev.ohs.fhir.model.r4.FhirDecimal
import dev.ohs.fhir.model.r4.Observation
import dev.ohs.fhir.model.r4.Period
import dev.ohs.fhir.model.r4.Quantity
import dev.ohs.fhir.model.r4.Uri
import dev.ohs.fhir.model.r4.terminologies.ObservationStatus
import edu.stanford.myheartcounts.standard.health.FhirValueMapper
import edu.stanford.myheartcounts.standard.health.HealthObservationCoding
import edu.stanford.myheartcounts.task.AlwaysAvailableTask
import org.grovealliance.core.foundation.TimeProvider
import java.math.BigDecimal
import java.time.Duration
import dev.ohs.fhir.model.r4.String as FhirString

/**
 * Turns timed test results into the observations they are stored as.
 */
interface TimedTestObservationMapper {

    /**
     * The observation of [result], which must have a positive duration and no negative measurement.
     * Its start and end are stored to the second.
     */
    fun map(result: TimedTestResult): Observation
}

/**
 * Default [TimedTestObservationMapper] implementation.
 */
class TimedTestObservationMapperImpl(
    private val timeProvider: TimeProvider,
    private val fhirValueMapper: FhirValueMapper,
) : TimedTestObservationMapper {

    override fun map(result: TimedTestResult): Observation {
        require(result.start < result.end) { "The test ends before it starts." }
        require(result.test.duration.toMillis() > 0) { "The test has no duration." }
        require(result.steps >= 0) { "The step count is negative." }
        require(result.distanceInMeters.isFinite() && result.distanceInMeters >= 0) { "The distance is invalid." }
        val isSixMinuteWalk = result.test == AlwaysAvailableTask.SIX_MINUTE_WALK.timedTest
        val distance = BigDecimal.valueOf(result.distanceInMeters)
        return Observation(
            id = result.id.toString(),
            status = Enumeration(value = ObservationStatus.Final),
            code = CodeableConcept(
                coding = listOfNotNull(
                    if (isSixMinuteWalk) loinc(code = TimedTestCoding.SIX_MINUTE_WALK_PROTOCOL) else null,
                    loinc(code = TimedTestCoding.PEDOMETER_PANEL),
                ),
            ),
            effective = Observation.Effective.Period(
                Period(
                    start = fhirValueMapper.mapDateTime(instant = result.start),
                    end = fhirValueMapper.mapDateTime(instant = result.end),
                ),
            ),
            issued = fhirValueMapper.mapInstant(instant = timeProvider.nowInstant()),
            method = result.distanceMethod?.let {
                CodeableConcept(coding = listOf(coding(system = TimedTestCoding.DISTANCE_METHOD_SYSTEM, code = it.code)))
            },
            component = listOfNotNull(
                if (isSixMinuteWalk) {
                    measurement(measurement = TimedTestCoding.Measurement.SixMinuteDistance, value = distance)
                } else {
                    null
                },
                measurement(
                    measurement = TimedTestCoding.Measurement.Steps,
                    value = BigDecimal.valueOf(result.steps.toLong()),
                ),
                measurement(measurement = TimedTestCoding.Measurement.Distance, value = distance),
                measurement(measurement = TimedTestCoding.Measurement.Duration, value = minutes(duration = result.test.duration)),
                Observation.Component(
                    code = CodeableConcept(coding = listOf(loinc(code = TimedTestCoding.EXERCISE_ACTIVITY))),
                    `value` = Observation.Component.Value.CodeableConcept(
                        CodeableConcept(
                            coding = listOf(loinc(code = TimedTestCoding.ACTIVITY_CODES.getValue(result.test.kind))),
                        ),
                    ),
                ),
            ),
        )
    }

    private fun measurement(measurement: TimedTestCoding.Measurement, value: BigDecimal) = Observation.Component(
        code = CodeableConcept(coding = listOf(loinc(code = measurement.loinc))),
        `value` = Observation.Component.Value.Quantity(
            Quantity(
                `value` = decimal(value = value),
                unit = FhirString(value = measurement.unit),
                system = Uri(value = HealthObservationCoding.UCUM_SYSTEM),
                code = Code(value = measurement.ucum),
            ),
        ),
    )

    /**
     * [value] with its own digits, so whole numbers such as the step count are stored as integers, as
     * iOS stores them, rather than with a trailing `.0`.
     */
    private fun decimal(value: BigDecimal) = Decimal(value = FhirDecimal.fromString(value.toPlainString()))

    private fun minutes(duration: Duration): BigDecimal =
        BigDecimal.valueOf(duration.toMillis() / MILLIS_PER_MINUTE).stripTrailingZeros()

    private fun loinc(code: String) = coding(system = HealthObservationCoding.LOINC_SYSTEM, code = code)

    private fun coding(system: String, code: String) = Coding(system = Uri(value = system), code = Code(value = code))

    private companion object {
        const val MILLIS_PER_MINUTE = 60_000.0
    }
}
