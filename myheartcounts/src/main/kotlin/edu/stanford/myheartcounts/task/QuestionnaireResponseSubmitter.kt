//
// This source file is part of the My Heart Counts Android open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package edu.stanford.myheartcounts.task

import dev.ohs.fhir.model.r4.Questionnaire
import dev.ohs.fhir.model.r4.QuestionnaireResponse
import edu.stanford.myheartcounts.dashboard.entry.QuestionnaireMeasurementWriter
import edu.stanford.myheartcounts.standard.QuestionnaireResponseUploader
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import org.grovealliance.core.logging.groveLogger
import org.grovealliance.scheduler.Event
import org.grovealliance.scheduler.Scheduler

/**
 * Settles a submitted questionnaire response: completes the event it answered, uploads it and
 * saves the measurements it reports.
 */
interface QuestionnaireResponseSubmitter {

    /**
     * Settles [response] to [questionnaire], completing [event] when given. Returns at once; the
     * work continues after the questionnaire is closed.
     */
    fun submit(
        response: QuestionnaireResponse,
        questionnaire: Questionnaire,
        event: Event?,
    )
}

/**
 * Default [QuestionnaireResponseSubmitter] implementation, working in [scope], which outlives the
 * questionnaire screen.
 */
class QuestionnaireResponseSubmitterImpl(
    private val scheduler: Scheduler,
    private val responseUploader: QuestionnaireResponseUploader,
    private val measurementWriter: QuestionnaireMeasurementWriter,
    private val scope: CoroutineScope,
) : QuestionnaireResponseSubmitter {
    private val logger by groveLogger()

    override fun submit(
        response: QuestionnaireResponse,
        questionnaire: Questionnaire,
        event: Event?,
    ) {
        scope.launch {
            event?.let { completed ->
                scheduler.complete(event = completed)
                    .onFailure { logger.e(it) { "Failed to complete ${completed.task.id}" } }
            }
            responseUploader.upload(response = response, questionnaire = questionnaire)
            measurementWriter.save(response = response, questionnaire = questionnaire)
        }
    }
}
