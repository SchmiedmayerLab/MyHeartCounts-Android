//
// This source file is part of the My Heart Counts Android open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package edu.stanford.myheartcounts.standard

import dev.ohs.fhir.model.r4.Questionnaire
import dev.ohs.fhir.model.r4.QuestionnaireResponse
import edu.stanford.myheartcounts.firebase.MHCFirestore
import edu.stanford.myheartcounts.firebase.mhcFirebaseLogger
import edu.stanford.myheartcounts.standard.health.FhirJson
import kotlinx.coroutines.tasks.await
import org.grovealliance.core.Module
import org.grovealliance.core.coroutines.runCatchingAsync
import org.grovealliance.questionnaire.QuestionnaireJson
import java.util.UUID

/**
 * Uploads a participant's completed questionnaire responses.
 */
interface QuestionnaireResponseUploader : Module {
    /**
     * Uploads [response] as the participant's answer to [questionnaire].
     */
    suspend fun upload(
        response: QuestionnaireResponse,
        questionnaire: Questionnaire,
    ): Result<Unit>
}

/**
 * Stores each response in the participant's questionnaire responses, named by its identifier.
 */
class MHCQuestionnaireUploader(
    private val firestore: MHCFirestore,
    private val questionnaireJson: QuestionnaireJson,
) : QuestionnaireResponseUploader {

    private val logger by mhcFirebaseLogger()

    /**
     * Stores [response] as built, keeping the questionnaire reference it carries.
     */
    override suspend fun upload(
        response: QuestionnaireResponse,
        questionnaire: Questionnaire,
    ): Result<Unit> = runCatchingAsync {
        val documentId = response.identifier?.value?.value?.takeIf { it.isNotBlank() }
            ?: UUID.randomUUID().toString()
        firestore.questionnaireResponses()
            .document(documentId)
            .set(FhirJson.toFirestoreMap(json = questionnaireJson.encodeResponse(response = response).getOrThrow()))
            .await()
        Unit
    }.onFailure { throwable ->
        logger.e(throwable) { "Could not store the questionnaire response." }
    }
}
