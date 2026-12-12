//
// This source file is part of the My Heart Counts Android open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package edu.stanford.myheartcounts.standard.health

import androidx.health.connect.client.records.BloodPressureRecord
import androidx.health.connect.client.records.HeartRateRecord
import androidx.health.connect.client.records.SpeedRecord
import androidx.health.connect.client.records.StepsRecord
import androidx.health.connect.client.records.metadata.Metadata
import androidx.health.connect.client.units.Pressure
import androidx.health.connect.client.units.Velocity
import com.google.common.truth.Truth.assertThat
import dev.ohs.fhir.model.r4.CodeableConcept
import dev.ohs.fhir.model.r4.Extension
import dev.ohs.fhir.model.r4.FhirDateTime
import dev.ohs.fhir.model.r4.Observation
import dev.ohs.fhir.model.r4.Quantity
import dev.ohs.fhir.model.r4.terminologies.ObservationStatus
import edu.stanford.myheartcounts.standard.MHCAppRevision
import edu.stanford.myheartcounts.standard.MHCAppRevisionFixtures
import kotlinx.datetime.toJavaLocalDateTime
import kotlinx.datetime.toJavaZoneOffset
import org.grovealliance.core.foundation.FakeTimeProvider
import org.grovealliance.health.RecordType
import org.junit.Test
import java.time.Instant
import java.time.ZoneOffset

class HealthObservationMapperTest {

    private val mapper = HealthObservationMapper(fhirValueMapper = FhirValueMapperImpl(timeProvider = FakeTimeProvider()))
    private val issuedAt: Instant = Instant.parse("2026-01-05T12:00:00Z")
    private val start: Instant = Instant.parse("2026-01-05T08:00:00Z")
    private val end: Instant = Instant.parse("2026-01-05T09:00:00Z")
    private val appRevision = MHCAppRevisionFixtures.create()

    @Test
    fun `it should map a steps record onto the LOINC code the backend defines`() {
        val record = StepsRecord(
            startTime = start,
            startZoneOffset = ZoneOffset.UTC,
            endTime = end,
            endZoneOffset = ZoneOffset.UTC,
            count = 4_200,
            metadata = Metadata.manualEntry(),
        )

        val observation = mapper.map(
            record = record,
            sampleType = HealthSampleType.of(recordType = RecordType.steps),
            issuedAt = issuedAt,
        ).single()

        assertThat(observation.status.value).isEqualTo(ObservationStatus.Final)
        assertThat(observation.code.coding.first().system?.value).isEqualTo("http://loinc.org")
        assertThat(observation.code.firstCode()).isEqualTo("41950-7")

        val quantity = observation.quantity()
        assertThat(quantity.number()).isEqualTo(4_200.0)
        assertThat(quantity.code?.value).isEqualTo("steps")
        assertThat(quantity.system?.value).isEqualTo("http://unitsofmeasure.org")

        assertThat(observation.issued?.value.instant()).isEqualTo(issuedAt)
    }

    @Test
    fun `it should record an interval as a period and a point measurement as a dateTime`() {
        val steps = StepsRecord(
            startTime = start,
            startZoneOffset = ZoneOffset.UTC,
            endTime = end,
            endZoneOffset = ZoneOffset.UTC,
            count = 10,
            metadata = Metadata.manualEntry(),
        )
        val interval = mapper.map(
            record = steps,
            sampleType = HealthSampleType.of(recordType = RecordType.steps),
            issuedAt = issuedAt,
        ).single()

        val period = (interval.effective as Observation.Effective.Period).value
        assertThat(period.start?.value.instant()).isEqualTo(start)
        assertThat(period.end?.value.instant()).isEqualTo(end)

        val bloodPressure = bloodPressureRecord()
        val instantaneous = mapper.map(
            record = bloodPressure,
            sampleType = HealthSampleType.of(recordType = RecordType.bloodPressure),
            issuedAt = issuedAt,
        ).single()

        assertThat((instantaneous.effective as Observation.Effective.DateTime).value.value.instant()).isEqualTo(start)
    }

    @Test
    fun `it should carry both blood pressure readings as components`() {
        val observation = mapper.map(
            record = bloodPressureRecord(),
            sampleType = HealthSampleType.of(recordType = RecordType.bloodPressure),
            issuedAt = issuedAt,
        ).single()

        assertThat(observation.code.firstCode()).isEqualTo("85354-9")
        assertThat(observation.value).isNull()

        val byCode = observation.component.associate { it.code.firstCode() to (it.value as Observation.Component.Value.Quantity).value }
        assertThat(byCode.keys).containsExactly("8480-6", "8462-4")
        assertThat(byCode.getValue("8480-6").number()).isEqualTo(120.0)
        assertThat(byCode.getValue("8462-4").number()).isEqualTo(80.0)
        assertThat(byCode.getValue("8480-6").code?.value).isEqualTo("mm[Hg]")
    }

    @Test
    fun `it should produce one observation per heart rate reading`() {
        // HealthKit delivers each beat measurement as its own sample, so a Health Connect record
        // holding a series has to be split for the two platforms' data to line up.
        val record = HeartRateRecord(
            startTime = start,
            startZoneOffset = ZoneOffset.UTC,
            endTime = end,
            endZoneOffset = ZoneOffset.UTC,
            samples = listOf(
                HeartRateRecord.Sample(time = start, beatsPerMinute = 62),
                HeartRateRecord.Sample(time = start.plusSeconds(60), beatsPerMinute = 71),
            ),
            metadata = Metadata.manualEntry(),
        )

        val observations = mapper.map(
            record = record,
            sampleType = HealthSampleType.of(recordType = RecordType.heartRate),
            issuedAt = issuedAt,
        )

        assertThat(observations).hasSize(2)
        assertThat(observations.map { it.quantity().number() })
            .containsExactly(62.0, 71.0)
        // Distinct ids, so a re-upload replaces each reading rather than collapsing the series.
        assertThat(observations.map { it.id }.toSet()).hasSize(2)
    }

    @Test
    fun `it should keep same-moment readings of different series types apart without record ids`() {
        // Staging keys every row by observation id alone, so these must not collide.
        val heartRate = HeartRateRecord(
            startTime = start,
            startZoneOffset = ZoneOffset.UTC,
            endTime = end,
            endZoneOffset = ZoneOffset.UTC,
            samples = listOf(HeartRateRecord.Sample(time = start, beatsPerMinute = 62)),
            metadata = Metadata.manualEntry(),
        )
        val speed = SpeedRecord(
            startTime = start,
            startZoneOffset = ZoneOffset.UTC,
            endTime = end,
            endZoneOffset = ZoneOffset.UTC,
            samples = listOf(SpeedRecord.Sample(time = start, speed = Velocity.metersPerSecond(1.4))),
            metadata = Metadata.manualEntry(),
        )

        val heartRateId = mapper.map(
            record = heartRate,
            sampleType = HealthSampleType.of(recordType = RecordType.heartRate),
            issuedAt = issuedAt,
        ).single().id
        val speedId = mapper.map(
            record = speed,
            sampleType = HealthSampleType.of(recordType = RecordType.speed),
            issuedAt = issuedAt,
        ).single().id

        assertThat(heartRateId).isNotEqualTo(speedId)
    }

    @Test
    fun `it should stamp the provenance every uploaded observation needs`() {
        val observation = mapper.map(
            record = bloodPressureRecord(),
            sampleType = HealthSampleType.of(recordType = RecordType.bloodPressure),
            issuedAt = issuedAt,
        ).single()

        val stamped = HealthObservationProvenance(
            appRevision = appRevision,
            studyId = "study-id",
            studyRevision = 4,
        ).applyTo(observation = observation)

        val byUrl = stamped.extension.associateBy { it.url }
        assertThat(byUrl.keys).containsExactly(
            HealthObservationProvenance.SAMPLE_UPLOAD_TIME_ZONE_URL,
            MHCAppRevision.URL,
            HealthObservationProvenance.PLATFORM_URL,
            HealthObservationProvenance.STUDY_ENROLLMENT_URL,
        )
        assertThat(byUrl.getValue(MHCAppRevision.URL).extension.map { it.url }).containsExactly(
            "${MHCAppRevision.URL}/version",
            "${MHCAppRevision.URL}/build",
            "${MHCAppRevision.URL}/bundleIdentifier",
            "${MHCAppRevision.URL}/osVersion",
        )
        assertThat((byUrl.getValue(HealthObservationProvenance.PLATFORM_URL).value as Extension.Value.String).value.value)
            .isEqualTo(HealthObservationProvenance.ANDROID_PLATFORM)

        val enrollment = byUrl.getValue(HealthObservationProvenance.STUDY_ENROLLMENT_URL)
        assertThat(enrollment.extension.map { it.url }).containsExactly(
            "${HealthObservationProvenance.STUDY_ENROLLMENT_URL}/study-id",
            "${HealthObservationProvenance.STUDY_ENROLLMENT_URL}/study-revision",
        )
    }

    @Test
    fun `it should drop the enrollment extension for an unenrolled participant`() {
        val observation = mapper.map(
            record = bloodPressureRecord(),
            sampleType = HealthSampleType.of(recordType = RecordType.bloodPressure),
            issuedAt = issuedAt,
        ).single()

        val enrolled = HealthObservationProvenance(appRevision = appRevision, studyId = "id", studyRevision = 1)
            .applyTo(observation = observation)
        val unenrolled = HealthObservationProvenance(appRevision = appRevision, studyId = null, studyRevision = null)
            .applyTo(observation = enrolled)

        assertThat(unenrolled.extension.map { it.url })
            .doesNotContain(HealthObservationProvenance.STUDY_ENROLLMENT_URL)
    }

    private fun bloodPressureRecord() = BloodPressureRecord(
        time = start,
        zoneOffset = ZoneOffset.UTC,
        systolic = Pressure.millimetersOfMercury(120.0),
        diastolic = Pressure.millimetersOfMercury(80.0),
        metadata = Metadata.manualEntry(),
    )

    private fun Observation.quantity(): Quantity = (value as Observation.Value.Quantity).value

    private fun Quantity.number(): Double = value?.value.toString().toDouble()

    private fun CodeableConcept.firstCode(): String? = coding.first().code?.value

    private fun FhirDateTime?.instant(): Instant? = (this as? FhirDateTime.DateTime)?.let {
        it.dateTime.toJavaLocalDateTime().toInstant(it.utcOffset.toJavaZoneOffset())
    }
}
