//
// This source file is part of the My Heart Counts Android open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package edu.stanford.myheartcounts.dashboard

import edu.stanford.myheartcounts.study.EnrolledStudyBundleProvider
import edu.stanford.myheartcounts.study.StudyBundleFiles
import org.grovealliance.core.coroutines.runCatchingAsync
import org.grovealliance.core.logging.groveLogger
import org.grovealliance.markdown.MarkdownDocument

/**
 * Supplies the study's explanations of the heart health score.
 */
interface HeartHealthExplainerSource {

    /**
     * The explanation of what the overall score is and how it is calculated, in the study's content
     * locale; `null` when the study has none or it cannot be read.
     */
    suspend fun scoreExplainer(): MarkdownDocument?
}

/**
 * Reads the explanations from the study bundle of the participant's enrollment.
 */
class HeartHealthExplainerSourceImpl(
    private val enrolledStudyBundleProvider: EnrolledStudyBundleProvider,
) : HeartHealthExplainerSource {

    private val logger by groveLogger()

    override suspend fun scoreExplainer(): MarkdownDocument? = runCatchingAsync {
        enrolledStudyBundleProvider.resolve(fileRef = StudyBundleFiles.HeartHealthExplainer.SCORE)
            .getOrThrow()
            ?.let { text -> MarkdownDocument.process(text = text) }
    }.onFailure { throwable ->
        logger.e(throwable) { "Failed to read the heart health score explainer" }
    }.getOrNull()
}
