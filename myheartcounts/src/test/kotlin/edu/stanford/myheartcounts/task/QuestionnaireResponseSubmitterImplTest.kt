//
// This source file is part of the My Heart Counts Android open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package edu.stanford.myheartcounts.task

import com.google.common.truth.Truth.assertThat
import edu.stanford.myheartcounts.dashboard.entry.FakeQuestionnaireMeasurementWriter
import edu.stanford.myheartcounts.standard.FakeQuestionnaireResponseUploader
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.grovealliance.questionnaire.fixtures.QuestionnaireFixtures
import org.grovealliance.questionnaire.fixtures.QuestionnaireResponseFixtures
import org.grovealliance.scheduler.FakeScheduler
import org.grovealliance.scheduler.fixtures.EventFixtures
import org.junit.Test

class QuestionnaireResponseSubmitterImplTest {
    private val scheduler = FakeScheduler()
    private val uploader = FakeQuestionnaireResponseUploader()
    private val writer = FakeQuestionnaireMeasurementWriter()

    @Test
    fun `completes the event, uploads the response and saves its measurements`() = runTest(UnconfinedTestDispatcher()) {
        // given
        val response = QuestionnaireResponseFixtures.create()

        // when
        submitter().submit(
            response = response,
            questionnaire = QuestionnaireFixtures.create(),
            event = EventFixtures.create(),
        )

        // then
        assertThat(scheduler.outcomes).hasSize(1)
        assertThat(uploader.uploads).containsExactly(response)
        assertThat(writer.saves).containsExactly(response)
    }

    @Test
    fun `completes nothing without an event`() = runTest(UnconfinedTestDispatcher()) {
        // when
        submitter().submit(
            response = QuestionnaireResponseFixtures.create(),
            questionnaire = QuestionnaireFixtures.create(),
            event = null,
        )

        // then
        assertThat(scheduler.outcomes).isEmpty()
        assertThat(uploader.uploads).hasSize(1)
    }

    private fun TestScope.submitter() = QuestionnaireResponseSubmitterImpl(
        scheduler = scheduler,
        responseUploader = uploader,
        measurementWriter = writer,
        scope = this,
    )
}
