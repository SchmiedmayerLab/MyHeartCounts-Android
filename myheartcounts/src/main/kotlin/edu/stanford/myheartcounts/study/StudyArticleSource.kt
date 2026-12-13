//
// This source file is part of the My Heart Counts Android open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package edu.stanford.myheartcounts.study

import org.grovealliance.core.coroutines.runCatchingAsync
import org.grovealliance.core.foundation.LocaleProvider
import org.grovealliance.markdown.MarkdownDocument
import org.grovealliance.scheduler.Event
import org.grovealliance.study.ScheduledTaskAction
import org.grovealliance.study.ScheduledTaskActionKey
import org.grovealliance.study.StudyContextKey

/**
 * Supplies the article a participant is asked to read.
 */
interface StudyArticleSource {
    /**
     * The article [event] asks the participant to read.
     *
     * Fails when the event carries no article, or when the study bundle does not hold one for it.
     */
    suspend fun article(event: Event): Result<MarkdownDocument>
}

/**
 * Reads articles from the study bundle of the enrollment that scheduled them, resolving each in the
 * [LocaleProvider.getCurrentLocale].
 */
class StudyArticleSourceImpl(
    private val enrolledStudyBundleProvider: EnrolledStudyBundleProvider,
) : StudyArticleSource {

    override suspend fun article(event: Event): Result<MarkdownDocument> = runCatchingAsync {
        val action = event.task.context[ScheduledTaskActionKey]
        require(action is ScheduledTaskAction.PresentInformational) {
            "The task ${event.task.id} does not present an article."
        }
        val text = enrolledStudyBundleProvider.resolve(
            fileRef = action.component.fileRef,
            enrollmentId = event.task.context[StudyContextKey]?.enrollmentId,
        ).getOrThrow()
        requireNotNull(text) {
            "The study bundle holds no article for the task ${event.task.id}."
        }
        MarkdownDocument.process(text = text)
    }
}
