//
// This source file is part of the My Heart Counts Android open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package edu.stanford.myheartcounts.standard.health

import androidx.health.connect.client.feature.ExperimentalMindfulnessSessionApi
import androidx.health.connect.client.records.ActiveCaloriesBurnedRecord
import androidx.health.connect.client.records.BasalBodyTemperatureRecord
import androidx.health.connect.client.records.BasalMetabolicRateRecord
import androidx.health.connect.client.records.BloodGlucoseRecord
import androidx.health.connect.client.records.BloodPressureRecord
import androidx.health.connect.client.records.BodyFatRecord
import androidx.health.connect.client.records.BodyTemperatureRecord
import androidx.health.connect.client.records.DistanceRecord
import androidx.health.connect.client.records.ExerciseSessionRecord
import androidx.health.connect.client.records.FloorsClimbedRecord
import androidx.health.connect.client.records.HeartRateRecord
import androidx.health.connect.client.records.HeartRateVariabilityRmssdRecord
import androidx.health.connect.client.records.HeightRecord
import androidx.health.connect.client.records.LeanBodyMassRecord
import androidx.health.connect.client.records.MindfulnessSessionRecord
import androidx.health.connect.client.records.OxygenSaturationRecord
import androidx.health.connect.client.records.Record
import androidx.health.connect.client.records.RespiratoryRateRecord
import androidx.health.connect.client.records.RestingHeartRateRecord
import androidx.health.connect.client.records.SleepSessionRecord
import androidx.health.connect.client.records.SpeedRecord
import androidx.health.connect.client.records.StepsRecord
import androidx.health.connect.client.records.TotalCaloriesBurnedRecord
import androidx.health.connect.client.records.Vo2MaxRecord
import androidx.health.connect.client.records.WeightRecord
import androidx.health.connect.client.records.WheelchairPushesRecord
import dev.ohs.fhir.model.r4.Code
import dev.ohs.fhir.model.r4.CodeableConcept
import dev.ohs.fhir.model.r4.Coding
import dev.ohs.fhir.model.r4.Enumeration
import dev.ohs.fhir.model.r4.Observation
import dev.ohs.fhir.model.r4.Period
import dev.ohs.fhir.model.r4.Quantity
import dev.ohs.fhir.model.r4.Uri
import dev.ohs.fhir.model.r4.terminologies.ObservationStatus
import org.grovealliance.health.RecordType
import java.time.Duration
import java.time.Instant
import dev.ohs.fhir.model.r4.String as FhirString

/**
 * Turns Health Connect records into the FHIR `Observation`s the study dataset is made of.
 *
 * A record that shares a collection with another platform's samples has to match them closely
 * enough that an analyst can treat the two as one series: same code, same unit, same timing fields.
 * Which records share a collection at all is decided by [HealthSampleType]; this only decides what
 * the resource looks like once they do.
 */
class HealthObservationMapper(
    private val fhirValueMapper: FhirValueMapper,
) {

    /**
     * The `Observation`s [record] produces.
     *
     * Usually one, but a record that carries a series of readings — a [HeartRateRecord] holds every
     * beat measured over its interval — produces one per reading.
     *
     * @param record The record to convert.
     * @param sampleType How the record is named in the study dataset.
     * @param issuedAt When the app is uploading this, recorded on every resource as FHIR `issued`.
     * @return The resources, or an empty list when the record carries nothing to report.
     */
    fun map(record: Record, sampleType: HealthSampleType, issuedAt: Instant): List<Observation> =
        readingsOf(record = record).map { reading ->
            observation(
                record = record,
                sampleType = sampleType,
                issuedAt = issuedAt,
                reading = reading,
            )
        }

    /**
     * Every measurement [record] carries.
     *
     * Most records hold one. A record that holds a *series* — Health Connect batches heart-rate and
     * speed readings into one record covering an interval — produces one per reading, so each
     * observation is a single measurement.
     */
    private fun readingsOf(record: Record): List<Reading> = when (record) {
        is HeartRateRecord -> record.samples.map { sample ->
            Reading(
                value = sample.beatsPerMinute.toDouble(),
                start = sample.time,
                end = sample.time,
                // The reading's own id has to stay stable across re-uploads and unique within the
                // series, and Health Connect only identifies the record as a whole.
                idSuffix = sample.time.toEpochMilli().toString(),
            )
        }

        is SpeedRecord -> record.samples.map { sample ->
            Reading(
                value = sample.speed.inMetersPerSecond,
                start = sample.time,
                end = sample.time,
                idSuffix = sample.time.toEpochMilli().toString(),
            )
        }

        else -> listOfNotNull(readingOf(record = record))
    }

    /**
     * What [record] measured and when, or `null` for a record type this app does not read.
     *
     * The per-type branches are unavoidable: Health Connect's `IntervalRecord` and
     * `InstantaneousRecord` are internal to the library, so neither the value nor the timing can be
     * read off a `Record` generically.
     */
    @Suppress("CyclomaticComplexMethod", "LongMethod")
    @OptIn(ExperimentalMindfulnessSessionApi::class)
    private fun readingOf(record: Record): Reading? = when (record) {
        is ActiveCaloriesBurnedRecord ->
            Reading(record.energy.inKilocalories, record.startTime, record.endTime)
        is BasalBodyTemperatureRecord ->
            Reading(record.temperature.inCelsius, record.time, record.time)
        is BasalMetabolicRateRecord ->
            Reading(record.basalMetabolicRate.inKilocaloriesPerDay, record.time, record.time)
        is HeartRateVariabilityRmssdRecord ->
            Reading(record.heartRateVariabilityMillis, record.time, record.time)
        is TotalCaloriesBurnedRecord ->
            Reading(record.energy.inKilocalories, record.startTime, record.endTime)
        is BloodGlucoseRecord ->
            Reading(record.level.inMilligramsPerDeciliter, record.time, record.time)
        // A blood pressure has no single reading; both go on as components below.
        is BloodPressureRecord -> Reading(null, record.time, record.time)
        is BodyFatRecord -> Reading(record.percentage.value, record.time, record.time)
        is BodyTemperatureRecord -> Reading(record.temperature.inCelsius, record.time, record.time)
        is DistanceRecord -> Reading(record.distance.inMeters, record.startTime, record.endTime)
        is FloorsClimbedRecord -> Reading(record.floors, record.startTime, record.endTime)
        // The backend's table expresses body height in centimeters; Health Connect reports meters.
        is HeightRecord ->
            Reading(record.height.inMeters * CENTIMETERS_PER_METER, record.time, record.time)
        is LeanBodyMassRecord -> Reading(record.mass.inKilograms, record.time, record.time)
        is OxygenSaturationRecord -> Reading(record.percentage.value, record.time, record.time)
        is RespiratoryRateRecord -> Reading(record.rate, record.time, record.time)
        is RestingHeartRateRecord ->
            Reading(record.beatsPerMinute.toDouble(), record.time, record.time)
        is StepsRecord -> Reading(record.count.toDouble(), record.startTime, record.endTime)
        is Vo2MaxRecord ->
            Reading(record.vo2MillilitersPerMinuteKilogram, record.time, record.time)
        is WeightRecord -> Reading(record.weight.inKilograms, record.time, record.time)
        is WheelchairPushesRecord ->
            Reading(record.count.toDouble(), record.startTime, record.endTime)
        // A session carries no reading of its own; its duration is the measurement.
        is ExerciseSessionRecord -> Reading(
            value = durationMinutes(start = record.startTime, end = record.endTime),
            start = record.startTime,
            end = record.endTime,
        )
        is MindfulnessSessionRecord -> Reading(
            value = durationMinutes(start = record.startTime, end = record.endTime),
            start = record.startTime,
            end = record.endTime,
        )
        is SleepSessionRecord -> Reading(
            value = durationMinutes(start = record.startTime, end = record.endTime),
            start = record.startTime,
            end = record.endTime,
        )
        else -> null
    }

    /**
     * One measurement: its value, if it has a single one, and the interval it covers.
     *
     * @param idSuffix Distinguishes this reading from the others in the same record, for a record
     * type that carries a series. `null` when the record is one measurement.
     */
    private data class Reading(
        val value: Double?,
        val start: Instant,
        val end: Instant,
        val idSuffix: String? = null,
    )

    private fun observation(
        record: Record,
        sampleType: HealthSampleType,
        issuedAt: Instant,
        reading: Reading,
    ): Observation {
        val recordId = record.metadata.id.ifEmpty { null }
        val coding = codingFor(record = record, sampleType = sampleType)
        return Observation(
            // Without a record id, the sample type stands in for it: staged rows share one key space, so
            // same-moment readings of two types must not end up under the same id. The separator is a
            // hyphen because a FHIR id allows only letters, digits, `-` and `.`.
            id = when {
                recordId == null -> "${sampleType.identifier}-${reading.idSuffix ?: reading.start.toEpochMilli()}"
                reading.idSuffix == null -> recordId
                else -> "$recordId-${reading.idSuffix}"
            },
            status = Enumeration(value = ObservationStatus.Final),
            code = codeableConcept(coding = coding),
            // A zero-length interval is a point measurement, and FHIR expresses those as a dateTime
            // rather than a period of no length.
            effective = if (reading.start == reading.end) {
                Observation.Effective.DateTime(fhirValueMapper.mapDateTime(instant = reading.start))
            } else {
                Observation.Effective.Period(
                    Period(
                        start = fhirValueMapper.mapDateTime(instant = reading.start),
                        end = fhirValueMapper.mapDateTime(instant = reading.end),
                    ),
                )
            },
            issued = fhirValueMapper.mapInstant(instant = issuedAt),
            `value` = reading.value
                ?.takeIf { coding.unit != null }
                ?.let { Observation.Value.Quantity(quantity(value = it, coding = coding)) },
            component = if (record is BloodPressureRecord) bloodPressureComponents(record = record) else emptyList(),
        )
    }

    /**
     * The systolic and diastolic readings, which FHIR models as components of one observation
     * rather than as two.
     */
    private fun bloodPressureComponents(record: BloodPressureRecord): List<Observation.Component> =
        listOf(
            SYSTOLIC_COMPONENT to record.systolic.inMillimetersOfMercury,
            DIASTOLIC_COMPONENT to record.diastolic.inMillimetersOfMercury,
        ).mapNotNull { (key, reading) ->
            val coding = HealthObservationCoding.forSampleType(sampleTypeIdentifier = key) ?: return@mapNotNull null
            Observation.Component(
                code = codeableConcept(coding = coding),
                `value` = Observation.Component.Value.Quantity(quantity(value = reading, coding = coding)),
            )
        }

    private fun codeableConcept(coding: HealthObservationCoding): CodeableConcept = CodeableConcept(
        coding = listOf(
            Coding(
                system = Uri(value = coding.system),
                code = Code(value = coding.code),
                display = FhirString(value = coding.display),
            ),
        ),
    )

    private fun quantity(value: Double, coding: HealthObservationCoding): Quantity = Quantity(
        `value` = fhirValueMapper.mapDecimal(value = value),
        unit = coding.unitDisplay?.let { FhirString(value = it) },
        system = Uri(value = HealthObservationCoding.UCUM_SYSTEM),
        code = coding.unit?.let { Code(value = it) },
    )

    /**
     * The coding for [sampleType], falling back to an Android-native one when the backend defines no
     * code for it — see [HealthObservationCoding.forHealthConnectRecord].
     */
    private fun codingFor(record: Record, sampleType: HealthSampleType): HealthObservationCoding =
        HealthObservationCoding.forSampleType(sampleTypeIdentifier = sampleType.identifier)
            ?: HealthObservationCoding.forHealthConnectRecord(
                recordTypeIdentifier = RecordType.from(record = record).identifier,
            )

    private fun durationMinutes(start: Instant, end: Instant): Double =
        Duration.between(start, end).toMillis().toDouble() / MILLIS_PER_MINUTE

    private companion object {
        const val CENTIMETERS_PER_METER = 100.0
        const val MILLIS_PER_MINUTE = 60_000.0
    }
}
