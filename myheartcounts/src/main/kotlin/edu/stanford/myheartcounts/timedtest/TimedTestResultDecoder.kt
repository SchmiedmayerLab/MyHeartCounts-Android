//
// This source file is part of the My Heart Counts Android open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

@file:Suppress("detekt:ReturnCount")

package edu.stanford.myheartcounts.timedtest

import edu.stanford.myheartcounts.standard.health.HealthObservationCoding
import org.grovealliance.studydefinition.TimedWalkingTestConfiguration
import java.time.DateTimeException
import java.time.Duration
import java.time.Instant
import java.time.OffsetDateTime
import java.util.UUID
import kotlin.math.roundToLong

/**
 * Reads timed test results from the observations they are stored as.
 */
interface TimedTestResultDecoder {

    /**
     * The result stored in the observation with the fields [data], or `null` when it is not a
     * complete timed test result.
     */
    fun decode(data: Map<String, Any?>): TimedTestResult?
}

/**
 * Default [TimedTestResultDecoder] implementation.
 */
class TimedTestResultDecoderImpl : TimedTestResultDecoder {

    override fun decode(data: Map<String, Any?>): TimedTestResult? {
        if (data[RESOURCE_TYPE] != OBSERVATION || data[STATUS] != FINAL) return null
        if (!hasLoinc(concept = data[CODE], code = TimedTestCoding.PEDOMETER_PANEL)) return null
        val id = (data[ID] as? String)?.let(::uuid) ?: return null
        val period = data[EFFECTIVE_PERIOD] as? Map<*, *> ?: return null
        val start = (period[START] as? String)?.let(::instant) ?: return null
        val end = (period[END] as? String)?.let(::instant)?.takeIf { it > start } ?: return null
        val components = (data[COMPONENT] as? List<*>).orEmpty().filterIsInstance<Map<*, *>>()
        val steps = value(
            components = components,
            measurement = TimedTestCoding.Measurement.Steps,
        )?.takeIf { it == it.toInt().toDouble() } ?: return null
        val distance = value(
            components = components,
            measurement = TimedTestCoding.Measurement.Distance,
        ) ?: return null
        return TimedTestResult(
            id = id,
            test = test(components = components) ?: return null,
            start = start,
            end = end,
            steps = steps.toInt(),
            distanceInMeters = distance,
            distanceMethod = TimedTestDistanceMethod.entries.firstOrNull {
                hasCode(
                    concept = data[METHOD],
                    system = TimedTestCoding.DISTANCE_METHOD_SYSTEM,
                    code = it.code,
                )
            },
        )
    }

    private fun test(components: List<Map<*, *>>): TimedWalkingTestConfiguration? {
        val minutes = value(
            components = components,
            measurement = TimedTestCoding.Measurement.Duration,
        )?.takeIf { it > 0 } ?: return null
        val activity = component(
            components = components,
            loinc = TimedTestCoding.EXERCISE_ACTIVITY,
        )?.get(VALUE_CONCEPT)
        val kind = TimedTestCoding.ACTIVITY_CODES.entries.firstOrNull { (_, code) ->
            hasLoinc(
                concept = activity,
                code = code,
            )
        }?.key ?: return null
        return TimedWalkingTestConfiguration(
            duration = Duration.ofMillis((minutes * MILLIS_PER_MINUTE).roundToLong()),
            kind = kind,
        )
    }

    /**
     * The value of [measurement], or `null` when it is missing, negative or in another unit.
     */
    private fun value(components: List<Map<*, *>>, measurement: TimedTestCoding.Measurement): Double? {
        val quantity = component(
            components = components,
            loinc = measurement.loinc,
        )?.get(VALUE_QUANTITY) as? Map<*, *> ?: return null
        val hasUnit = when (quantity[SYSTEM]) {
            HealthObservationCoding.UCUM_SYSTEM -> quantity[CODE] == measurement.ucum
            // Older results repeat the measurement's own code in place of a unit code.
            HealthObservationCoding.LOINC_SYSTEM ->
                quantity[CODE] == measurement.loinc && quantity[UNIT] == measurement.legacyUnit
            else -> false
        }
        return (quantity[VALUE] as? Number)?.toDouble()?.takeIf { hasUnit && it.isFinite() && it >= 0 }
    }

    private fun component(components: List<Map<*, *>>, loinc: String): Map<*, *>? =
        components.firstOrNull {
            hasLoinc(
                concept = it[CODE],
                code = loinc,
            )
        }

    private fun hasLoinc(concept: Any?, code: String): Boolean = hasCode(
        concept = concept,
        system = HealthObservationCoding.LOINC_SYSTEM,
        code = code,
    )

    private fun hasCode(concept: Any?, system: String, code: String): Boolean =
        ((concept as? Map<*, *>)?.get(CODING) as? List<*>).orEmpty()
            .filterIsInstance<Map<*, *>>()
            .any { it[SYSTEM] == system && it[CODE] == code }

    private fun instant(text: String): Instant? = try {
        OffsetDateTime.parse(text).toInstant()
    } catch (_: DateTimeException) {
        null
    }

    private fun uuid(text: String): UUID? = try {
        UUID.fromString(text)
    } catch (_: IllegalArgumentException) {
        null
    }

    private companion object {
        const val MILLIS_PER_MINUTE = 60_000.0

        const val RESOURCE_TYPE = "resourceType"
        const val OBSERVATION = "Observation"
        const val STATUS = "status"
        const val FINAL = "final"
        const val ID = "id"
        const val CODE = "code"
        const val CODING = "coding"
        const val SYSTEM = "system"
        const val METHOD = "method"
        const val COMPONENT = "component"
        const val VALUE_QUANTITY = "valueQuantity"
        const val VALUE_CONCEPT = "valueCodeableConcept"
        const val VALUE = "value"
        const val UNIT = "unit"
        const val EFFECTIVE_PERIOD = "effectivePeriod"
        const val START = "start"
        const val END = "end"
    }
}
