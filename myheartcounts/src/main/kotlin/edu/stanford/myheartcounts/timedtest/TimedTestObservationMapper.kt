//
// This source file is part of the My Heart Counts Android open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package edu.stanford.myheartcounts.timedtest

import edu.stanford.myheartcounts.standard.health.HealthObservationCoding
import org.grovealliance.core.time.TimeProvider
import org.grovealliance.studydefinition.TimedWalkingTestConfiguration
import org.hl7.fhir.r4.model.CodeableConcept
import org.hl7.fhir.r4.model.Coding
import org.hl7.fhir.r4.model.Observation
import org.hl7.fhir.r4.model.Period
import org.hl7.fhir.r4.model.Quantity
import java.math.BigDecimal
import java.time.Duration
import java.util.Date

/**
 * Turns timed test results into the observations they are stored as.
 */
interface TimedTestObservationMapper {

    /**
     * The observation of [result], which must have a positive duration and no negative measurement.
     */
    fun map(result: TimedTestResult): Observation
}

/**
 * Default [TimedTestObservationMapper] implementation.
 */
class TimedTestObservationMapperImpl(
    private val timeProvider: TimeProvider,
) : TimedTestObservationMapper {

    override fun map(result: TimedTestResult): Observation {
        require(result.start < result.end) { "The test ends before it starts." }
        require(result.steps >= 0) { "The step count is negative." }
        require(result.distanceInMeters.isFinite() && result.distanceInMeters >= 0) { "The distance is invalid." }
        return Observation().apply {
            id = result.id.toString()
            status = Observation.ObservationStatus.FINAL
            effective = Period()
                .setStart(Date.from(result.start))
                .setEnd(Date.from(result.end))
            issued = Date.from(timeProvider.nowInstant())
            result.distanceMethod?.let {
                method = CodeableConcept(Coding(TimedTestCoding.DISTANCE_METHOD_SYSTEM, it.code, null))
            }
            val distance = BigDecimal.valueOf(result.distanceInMeters)
            if (result.test == SIX_MINUTE_WALK) {
                code.addCoding(loinc(code = TimedTestCoding.SIX_MINUTE_WALK_PROTOCOL))
                addMeasurement(
                    measurement = TimedTestCoding.Measurement.SixMinuteDistance,
                    value = distance,
                )
            }
            code.addCoding(loinc(code = TimedTestCoding.PEDOMETER_PANEL))
            addMeasurement(
                measurement = TimedTestCoding.Measurement.Steps,
                value = BigDecimal.valueOf(result.steps.toLong()),
            )
            addMeasurement(
                measurement = TimedTestCoding.Measurement.Distance,
                value = distance,
            )
            addMeasurement(
                measurement = TimedTestCoding.Measurement.Duration,
                value = minutes(duration = result.test.duration),
            )
            addComponent()
                .setCode(CodeableConcept(loinc(code = TimedTestCoding.EXERCISE_ACTIVITY)))
                .setValue(CodeableConcept(loinc(code = TimedTestCoding.ACTIVITY_CODES.getValue(result.test.kind))))
        }
    }

    private fun Observation.addMeasurement(measurement: TimedTestCoding.Measurement, value: BigDecimal) {
        addComponent()
            .setCode(CodeableConcept(loinc(code = measurement.loinc)))
            .setValue(
                Quantity()
                    .setValue(value)
                    .setUnit(measurement.unit)
                    .setSystem(HealthObservationCoding.UCUM_SYSTEM)
                    .setCode(measurement.ucum),
            )
    }

    private fun minutes(duration: Duration): BigDecimal =
        BigDecimal.valueOf(duration.toMillis() / MILLIS_PER_MINUTE).stripTrailingZeros()

    private fun loinc(code: String) = Coding(HealthObservationCoding.LOINC_SYSTEM, code, null)

    private companion object {
        const val MILLIS_PER_MINUTE = 60_000.0
        const val SIX_MINUTES = 6L

        val SIX_MINUTE_WALK = TimedWalkingTestConfiguration(
            duration = Duration.ofMinutes(SIX_MINUTES),
            kind = TimedWalkingTestConfiguration.Kind.WALKING,
        )
    }
}
