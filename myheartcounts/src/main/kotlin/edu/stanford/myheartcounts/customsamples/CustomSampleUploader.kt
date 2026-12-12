//
// This source file is part of the My Heart Counts Android open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
// SPDX-License-Identifier: MIT
//

package edu.stanford.myheartcounts.customsamples

import dev.ohs.fhir.model.r4.Code
import dev.ohs.fhir.model.r4.CodeableConcept
import dev.ohs.fhir.model.r4.Coding
import dev.ohs.fhir.model.r4.Enumeration
import dev.ohs.fhir.model.r4.Identifier
import dev.ohs.fhir.model.r4.Observation
import dev.ohs.fhir.model.r4.Period
import dev.ohs.fhir.model.r4.Quantity
import dev.ohs.fhir.model.r4.Uri
import dev.ohs.fhir.model.r4.terminologies.ObservationStatus
import edu.stanford.myheartcounts.firebase.FirebaseSchema
import edu.stanford.myheartcounts.firebase.MHCFirestore
import edu.stanford.myheartcounts.standard.MHCAppRevision
import edu.stanford.myheartcounts.standard.health.FhirJson
import edu.stanford.myheartcounts.standard.health.FhirValueMapper
import edu.stanford.myheartcounts.standard.health.HealthObservationProvenance
import kotlinx.coroutines.tasks.await
import kotlinx.serialization.json.Json
import org.grovealliance.core.coroutines.runCatchingAsync
import org.grovealliance.core.foundation.TimeProvider
import org.grovealliance.study.StudyManager
import dev.ohs.fhir.model.r4.String as FhirString

/**
 * Stores custom observations with stable document identifiers and the participant's provenance.
 */
interface CustomSampleUploader {
    suspend fun upload(samples: List<CustomQuantitySample>): Result<Unit>
}

class CustomSampleUploaderImpl(
    private val firestore: MHCFirestore,
    private val appRevision: MHCAppRevision,
    private val studyManager: StudyManager,
    private val timeProvider: TimeProvider,
    private val fhirValueMapper: FhirValueMapper,
) : CustomSampleUploader {

    override suspend fun upload(samples: List<CustomQuantitySample>): Result<Unit> = runCatchingAsync {
        val user = firestore.userDocument()
        val enrollment = studyManager.studyEnrollments().firstOrNull()
        val provenance = HealthObservationProvenance(
            appRevision = appRevision,
            studyId = enrollment?.studyId?.toString(),
            studyRevision = enrollment?.studyRevision?.toInt(),
        )
        val encoded = samples.map { sample ->
            require(sample.value.isFinite() && sample.timeRange.endExclusive >= sample.timeRange.start)
            val observation = provenance.applyTo(observation = observation(sample = sample))
            sample to FhirJson.toFirestoreMap(json = Json.encodeToString(Observation.serializer(), observation))
        }
        encoded.chunked(BATCH_SIZE).forEach { chunk ->
            user.firestore.batch().apply {
                chunk.forEach { (sample, data) ->
                    val collection = user.collection("${FirebaseSchema.Collection.HEALTH_OBSERVATIONS_PREFIX}${sample.type.id}")
                    set(collection.document(sample.id.toString()), data)
                }
            }.commit().await()
        }
    }

    private fun observation(sample: CustomQuantitySample): Observation {
        val isBloodLipids = sample.type == CustomQuantitySampleType.BloodLipids
        val id = sample.id.toString()
        return Observation(
            id = id,
            identifier = listOf(Identifier(`value` = FhirString(value = id))),
            status = Enumeration(value = ObservationStatus.Final),
            code = CodeableConcept(
                coding = listOfNotNull(
                    coding(system = SPEZI_SYSTEM, code = sample.type.id),
                    if (isBloodLipids) coding(system = LOINC_SYSTEM, code = LDL_CODE) else null,
                ),
            ),
            effective = if (sample.timeRange.start == sample.timeRange.endExclusive) {
                Observation.Effective.DateTime(fhirValueMapper.mapDateTime(instant = sample.timeRange.start))
            } else {
                Observation.Effective.Period(
                    Period(
                        start = fhirValueMapper.mapDateTime(instant = sample.timeRange.start),
                        end = fhirValueMapper.mapDateTime(instant = sample.timeRange.endExclusive),
                    ),
                )
            },
            issued = fhirValueMapper.mapInstant(instant = timeProvider.nowInstant()),
            `value` = Observation.Value.Quantity(
                Quantity(
                    `value` = fhirValueMapper.mapDecimal(value = sample.value),
                    unit = FhirString(value = sample.type.unit.symbols.first()),
                    system = Uri(value = if (isBloodLipids) LOINC_SYSTEM else SPEZI_SYSTEM),
                    code = Code(value = if (isBloodLipids) LDL_CODE else sample.type.id),
                ),
            ),
        )
    }

    private fun coding(system: String, code: String): Coding = Coding(
        system = Uri(value = system),
        code = Code(value = code),
    )

    private companion object {
        const val BATCH_SIZE = 100
        const val SPEZI_SYSTEM = "https://spezi.stanford.edu"
        const val LOINC_SYSTEM = "http://loinc.org"
        const val LDL_CODE = "18262-6"
    }
}
