//
// This source file is part of the My Heart Counts Android open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package edu.stanford.myheartcounts.study

import dev.ohs.fhir.model.r4.Questionnaire
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import org.grovealliance.core.coroutines.runCatchingAsync
import org.grovealliance.core.foundation.LocaleProvider
import org.grovealliance.questionnaire.QuestionnaireJson
import org.grovealliance.scheduler.Event
import org.grovealliance.study.ScheduledTaskAction
import org.grovealliance.study.ScheduledTaskActionKey
import org.grovealliance.study.StudyContextKey
import org.grovealliance.studydefinition.FileReference
import java.util.UUID

/**
 * Supplies the questionnaire a participant is asked to answer.
 */
interface StudyQuestionnaireSource {
    /**
     * The questionnaire [event] asks the participant to answer; a failure when there is none.
     */
    suspend fun questionnaire(event: Event): Result<Questionnaire>

    /**
     * The questionnaire [fileRef] refers to in the study bundle of the participant's enrollment.
     */
    suspend fun questionnaire(fileRef: FileReference): Result<Questionnaire>
}

/**
 * Reads questionnaires from the study bundle of the participant's enrollment, or of the enrollment
 * that scheduled them, in the [LocaleProvider.getCurrentLocale].
 */
class StudyQuestionnaireSourceImpl(
    private val enrolledStudyBundleProvider: EnrolledStudyBundleProvider,
    private val ioDispatcher: CoroutineDispatcher,
    private val questionnaireJson: QuestionnaireJson,
) : StudyQuestionnaireSource {

    override suspend fun questionnaire(event: Event): Result<Questionnaire> = runCatchingAsync {
        val action = event.task.context[ScheduledTaskActionKey]
        require(action is ScheduledTaskAction.AnswerQuestionnaire) {
            "The task ${event.task.id} does not present a questionnaire."
        }
        read(
            fileRef = action.component.fileRef,
            enrollmentId = event.task.context[StudyContextKey]?.enrollmentId,
        )
    }

    override suspend fun questionnaire(fileRef: FileReference): Result<Questionnaire> = runCatchingAsync {
        read(fileRef = fileRef)
    }

    private suspend fun read(fileRef: FileReference, enrollmentId: UUID? = null): Questionnaire {
        val text = enrolledStudyBundleProvider.resolve(
            fileRef = fileRef,
            enrollmentId = enrollmentId,
        ).getOrThrow()
        requireNotNull(text) {
            "The study bundle holds no questionnaire at $fileRef."
        }
        return withContext(ioDispatcher) {
            questionnaireJson.decodeQuestionnaire(json = text)
        }.getOrThrow()
    }
}
