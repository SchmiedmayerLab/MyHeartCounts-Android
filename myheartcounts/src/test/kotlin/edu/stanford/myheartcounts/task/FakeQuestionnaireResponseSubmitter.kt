//
// This source file is part of the My Heart Counts Android open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package edu.stanford.myheartcounts.task

import dev.ohs.fhir.model.r4.Questionnaire
import dev.ohs.fhir.model.r4.QuestionnaireResponse
import org.grovealliance.scheduler.Event

/**
 * A [QuestionnaireResponseSubmitter] recording what it was asked to submit.
 */
class FakeQuestionnaireResponseSubmitter : QuestionnaireResponseSubmitter {
    private val mutableSubmissions = mutableListOf<Submission>()

    /**
     * The submissions, in order.
     */
    val submissions: List<Submission> get() = mutableSubmissions.toList()

    override fun submit(
        response: QuestionnaireResponse,
        questionnaire: Questionnaire,
        event: Event?,
    ) {
        mutableSubmissions += Submission(
            response = response,
            questionnaire = questionnaire,
            event = event,
        )
    }

    /**
     * One recorded submission.
     */
    data class Submission(
        val response: QuestionnaireResponse,
        val questionnaire: Questionnaire,
        val event: Event?,
    )
}
