//
// This source file is part of the My Heart Counts Android open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package edu.stanford.myheartcounts.task

import dev.ohs.fhir.model.r4.Questionnaire
import edu.stanford.myheartcounts.standard.QuestionnaireResponseContextProvider
import edu.stanford.myheartcounts.study.StudyQuestionnaireSource
import kotlinx.coroutines.flow.first
import org.grovealliance.core.coroutines.runCatchingAsync
import org.grovealliance.core.foundation.TimeProvider
import org.grovealliance.foundation.andThen
import org.grovealliance.questionnaire.QuestionnaireConfig
import org.grovealliance.questionnaire.QuestionnaireConfigSource
import org.grovealliance.scheduler.Event
import org.grovealliance.scheduler.InstantRange
import org.grovealliance.scheduler.Scheduler
import java.time.Instant

/**
 * Configures the questionnaire a [QuestionnaireRequest] names, from the study bundle, with the
 * participant's response context. Submitting settles the response through [submitter].
 */
class MHCQuestionnaireConfigSource(
    private val requestMapper: QuestionnaireRequestMapper,
    private val questionnaires: StudyQuestionnaireSource,
    private val scheduler: Scheduler,
    private val responseContexts: QuestionnaireResponseContextProvider,
    private val submitter: QuestionnaireResponseSubmitter,
    private val timeProvider: TimeProvider,
) : QuestionnaireConfigSource {

    override suspend fun load(id: String): Result<QuestionnaireConfig> =
        requestMapper.mapRequest(id = id).andThen { request ->
            when (request) {
                is QuestionnaireRequest.ScheduledEvent -> event(request = request).andThen { event ->
                    questionnaires.questionnaire(event = event).map { questionnaire ->
                        config(
                            questionnaire = questionnaire,
                            completedEvent = event.takeIf { request.completesEvent },
                        )
                    }
                }
                is QuestionnaireRequest.StudyFile -> questionnaires.questionnaire(fileRef = request.fileRef)
                    .map { config(questionnaire = it, completedEvent = null) }
            }
        }

    private suspend fun event(request: QuestionnaireRequest.ScheduledEvent): Result<Event> = runCatchingAsync {
        val start = Instant.ofEpochMilli(request.occurrenceStartMillis)
        val id = Event.Id(taskId = request.taskId, occurrenceStart = start)
        val events = scheduler.queryEvents(
            taskId = request.taskId,
            range = InstantRange(
                start = start,
                endExclusive = maxOf(start, timeProvider.nowInstant()).plusMillis(1),
            ),
        ).first()
        requireNotNull(events.firstOrNull { it.id == id }) { "No event $id is scheduled." }
    }

    private fun config(
        questionnaire: Questionnaire,
        completedEvent: Event?,
    ) = QuestionnaireConfig(
        questionnaire = questionnaire,
        responseContext = responseContexts.responseContext(),
        onSubmit = { response ->
            submitter.submit(
                response = response,
                questionnaire = questionnaire,
                event = completedEvent,
            )
            Result.success(Unit)
        },
    )
}
