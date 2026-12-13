//
// This source file is part of the My Heart Counts Android open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package edu.stanford.myheartcounts.timedtest

import dev.ohs.fhir.model.r4.Observation
import edu.stanford.myheartcounts.firebase.MHCFirestore
import edu.stanford.myheartcounts.standard.MHCAppRevision
import edu.stanford.myheartcounts.standard.health.FhirJson
import edu.stanford.myheartcounts.standard.health.HealthObservationProvenance
import kotlinx.coroutines.tasks.await
import kotlinx.serialization.json.Json
import org.grovealliance.core.coroutines.runCatchingAsync
import org.grovealliance.study.StudyManager

/**
 * Stores timed test results with the participant's other health observations.
 */
interface TimedTestResultUploader {

    /**
     * Stores [result], replacing an earlier upload of the same result. Suspends until the server has
     * it, which while offline is only once the device is connected again.
     */
    suspend fun upload(result: TimedTestResult): Result<Unit>
}

/**
 * Default [TimedTestResultUploader] implementation.
 */
class TimedTestResultUploaderImpl(
    private val firestore: MHCFirestore,
    private val appRevision: MHCAppRevision,
    private val studyManager: StudyManager,
    private val mapper: TimedTestObservationMapper,
) : TimedTestResultUploader {

    override suspend fun upload(result: TimedTestResult): Result<Unit> = runCatchingAsync {
        val enrollment = studyManager.studyEnrollments().firstOrNull()
        val observation = HealthObservationProvenance(
            appRevision = appRevision,
            studyId = enrollment?.studyId?.toString(),
            studyRevision = enrollment?.studyRevision?.toInt(),
        ).applyTo(observation = mapper.map(result = result))
        firestore.healthObservations(sampleTypeIdentifier = TimedTestCoding.SAMPLE_TYPE)
            .document(result.id.toString())
            .set(FhirJson.toFirestoreMap(json = Json.encodeToString(Observation.serializer(), observation)))
            .await()
    }
}
