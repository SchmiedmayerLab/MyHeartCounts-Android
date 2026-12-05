//
// This source file is part of the My Heart Counts Android open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package edu.stanford.myheartcounts.task

import kotlinx.serialization.Serializable
import org.grovealliance.studydefinition.FileReference

/**
 * A questionnaire the participant is asked to answer, and what answering it settles.
 */
@Serializable
sealed interface QuestionnaireRequest {

    /**
     * The questionnaire of the scheduled event of task [taskId] starting at
     * [occurrenceStartMillis], which is completed on submit when [completesEvent] is set.
     */
    @Serializable
    data class ScheduledEvent(
        val taskId: String,
        val occurrenceStartMillis: Long,
        val completesEvent: Boolean,
    ) : QuestionnaireRequest

    /**
     * The study bundle's questionnaire at [fileRef], answered outside any schedule.
     */
    @Serializable
    data class StudyFile(val fileRef: FileReference) : QuestionnaireRequest
}
