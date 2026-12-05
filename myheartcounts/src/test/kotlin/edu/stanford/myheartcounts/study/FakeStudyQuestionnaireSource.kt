//
// This source file is part of the My Heart Counts Android open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package edu.stanford.myheartcounts.study

import dev.ohs.fhir.model.r4.Questionnaire
import org.grovealliance.questionnaire.fixtures.QuestionnaireFixtures
import org.grovealliance.scheduler.Event
import org.grovealliance.studydefinition.FileReference

/**
 * A [StudyQuestionnaireSource] returning a configured result for every event.
 */
class FakeStudyQuestionnaireSource : StudyQuestionnaireSource {
    private var result: Result<Questionnaire> = Result.success(QuestionnaireFixtures.create())

    /**
     * Sets what [questionnaire] returns.
     */
    fun setResult(result: Result<Questionnaire>) {
        this.result = result
    }

    override suspend fun questionnaire(event: Event): Result<Questionnaire> = result

    override suspend fun questionnaire(fileRef: FileReference): Result<Questionnaire> = result
}
