//
// This source file is part of the My Heart Counts Android open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package edu.stanford.myheartcounts.study

import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.test.runTest
import org.grovealliance.foundation.fixtures.UUIDFixtures
import org.grovealliance.scheduler.Event
import org.grovealliance.scheduler.TaskContext
import org.grovealliance.scheduler.fixtures.EventFixtures
import org.grovealliance.scheduler.fixtures.TaskFixtures
import org.grovealliance.study.ScheduledTaskAction
import org.grovealliance.study.ScheduledTaskActionKey
import org.grovealliance.study.StudyContextKey
import org.grovealliance.study.fixtures.ScheduledTaskActionFixtures
import org.grovealliance.study.fixtures.StudyContextFixtures
import org.grovealliance.studydefinition.FileReference
import org.grovealliance.studydefinition.fixtures.ComponentFixtures
import org.grovealliance.studydefinition.fixtures.FileReferenceFixtures
import org.grovealliance.studydefinition.fixtures.StudyBundleFixtures
import org.junit.Test

class StudyArticleSourceImplTest {

    private val enrollmentId = UUIDFixtures.repeating('e')
    private val enrolledStudyBundleProvider = FakeEnrolledStudyBundleProvider()
    private val source = StudyArticleSourceImpl(enrolledStudyBundleProvider = enrolledStudyBundleProvider)

    @Test
    fun `reads the article from the study bundle of the enrollment that scheduled it`() = runTest {
        // given
        enrolledStudyBundleProvider.setBundle(bundle = Result.success(StudyBundleFixtures.exampleBundle()))

        // when
        val article = source.article(event = event(filename = "welcome"))

        // then
        assertThat(article.getOrNull()?.blocks).isNotEmpty()
        assertThat(enrolledStudyBundleProvider.requestedEnrollmentIds).containsExactly(enrollmentId)
    }

    @Test
    fun `fails when the study bundle holds no such article`() = runTest {
        // given
        enrolledStudyBundleProvider.setBundle(bundle = Result.success(StudyBundleFixtures.exampleBundle()))

        // when
        val article = source.article(event = event(filename = "missing"))

        // then
        assertThat(article.isFailure).isTrue()
    }

    @Test
    fun `fails for an event that presents no article`() = runTest {
        // given
        enrolledStudyBundleProvider.setBundle(bundle = Result.success(StudyBundleFixtures.exampleBundle()))

        // when
        val article = source.article(
            event = event(action = ScheduledTaskActionFixtures.createPromptTimedWalkingTest()),
        )

        // then
        assertThat(article.isFailure).isTrue()
        assertThat(enrolledStudyBundleProvider.requestedEnrollmentIds).isEmpty()
    }

    private fun event(
        filename: String = "welcome",
        action: ScheduledTaskAction = ScheduledTaskActionFixtures.createPresentInformational(
            component = ComponentFixtures.createInformational(
                fileRef = FileReferenceFixtures.create(
                    category = FileReference.Category.informationalArticle,
                    filename = filename,
                    fileExtension = "md",
                ),
            ),
        ),
    ): Event = EventFixtures.create(
        task = TaskFixtures.create(
            context = TaskContext().apply {
                this[ScheduledTaskActionKey] = action
                this[StudyContextKey] = StudyContextFixtures.create(enrollmentId = enrollmentId)
            },
        ),
    )
}
