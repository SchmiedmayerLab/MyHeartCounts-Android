//
// This source file is part of the My Heart Counts Android open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package edu.stanford.myheartcounts.standard

import org.grovealliance.questionnaire.QuestionnaireConfig

/**
 * A [QuestionnaireResponseContextProvider] answering with the context last set, empty until then.
 */
class FakeQuestionnaireResponseContextProvider : QuestionnaireResponseContextProvider {
    private var responseContext = QuestionnaireConfig.ResponseContext()

    /**
     * Sets what [responseContext] returns.
     */
    fun setResponseContext(responseContext: QuestionnaireConfig.ResponseContext) {
        this.responseContext = responseContext
    }

    override fun responseContext(): QuestionnaireConfig.ResponseContext = responseContext
}
