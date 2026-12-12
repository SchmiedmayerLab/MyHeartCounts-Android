//
// This source file is part of the My Heart Counts Android open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package edu.stanford.myheartcounts.task

import com.google.common.truth.Truth.assertThat
import dev.ohs.fhir.model.r4.Reference
import dev.ohs.fhir.model.r4.Uri
import edu.stanford.myheartcounts.standard.FakeQuestionnaireResponseContextProvider
import edu.stanford.myheartcounts.study.FakeStudyQuestionnaireSource
import edu.stanford.myheartcounts.study.StudyBundleFiles
import kotlinx.coroutines.test.runTest
import org.grovealliance.core.foundation.FakeTimeProvider
import org.grovealliance.questionnaire.QuestionnaireConfig
import org.grovealliance.questionnaire.fixtures.QuestionnaireFixtures
import org.grovealliance.questionnaire.fixtures.QuestionnaireResponseFixtures
import org.grovealliance.scheduler.Event
import org.grovealliance.scheduler.FakeScheduler
import org.grovealliance.scheduler.fixtures.EventFixtures
import org.grovealliance.scheduler.fixtures.TaskFixtures
import org.junit.Before
import org.junit.Test

class MHCQuestionnaireConfigSourceTest {
    private val requestMapper = QuestionnaireRequestMapperImpl()
    private val questionnaires = FakeStudyQuestionnaireSource()
    private val scheduler = FakeScheduler()
    private val responseContexts = FakeQuestionnaireResponseContextProvider()
    private val submitter = FakeQuestionnaireResponseSubmitter()
    private val source = MHCQuestionnaireConfigSource(
        requestMapper = requestMapper,
        questionnaires = questionnaires,
        scheduler = scheduler,
        responseContexts = responseContexts,
        submitter = submitter,
        timeProvider = FakeTimeProvider(),
    )
    private val questionnaire = QuestionnaireFixtures.create(url = "who5")
    private val event = EventFixtures.create(task = TaskFixtures.create(id = "who5"))

    @Before
    fun setup() {
        questionnaires.setResult(result = Result.success(questionnaire))
        scheduler.setEvents(events = listOf(event))
    }

    @Test
    fun `configures a study file's questionnaire with the participant's response context`() = runTest {
        // given
        val context = QuestionnaireConfig.ResponseContext(subject = Reference(type = Uri(value = "Patient")))
        responseContexts.setResponseContext(responseContext = context)

        // when
        val config = source.load(id = fileId()).getOrThrow()

        // then
        assertThat(config.questionnaire).isEqualTo(questionnaire)
        assertThat(config.responseContext).isEqualTo(context)
    }

    @Test
    fun `a study file's response is submitted without an event`() = runTest {
        // given
        val response = QuestionnaireResponseFixtures.create()
        val config = source.load(id = fileId()).getOrThrow()

        // when
        val result = config.onSubmit(response)

        // then
        assertThat(result.isSuccess).isTrue()
        assertThat(submitter.submissions).containsExactly(
            FakeQuestionnaireResponseSubmitter.Submission(
                response = response,
                questionnaire = questionnaire,
                event = null,
            ),
        )
    }

    @Test
    fun `an event's response is submitted with the event it completes`() = runTest {
        // given
        val config = source.load(id = eventId(event = event, completesEvent = true)).getOrThrow()

        // when
        config.onSubmit(QuestionnaireResponseFixtures.create())

        // then
        assertThat(submitter.submissions.single().event).isEqualTo(event)
    }

    @Test
    fun `an event that is not to be completed is left out of the submission`() = runTest {
        // given
        val config = source.load(id = eventId(event = event, completesEvent = false)).getOrThrow()

        // when
        config.onSubmit(QuestionnaireResponseFixtures.create())

        // then
        assertThat(submitter.submissions.single().event).isNull()
    }

    @Test
    fun `an event no longer scheduled fails`() = runTest {
        // given
        scheduler.setEvents(events = emptyList())

        // when
        val result = source.load(id = eventId(event = event, completesEvent = true))

        // then
        assertThat(result.isFailure).isTrue()
    }

    @Test
    fun `an id naming no request fails`() = runTest {
        // when
        val result = source.load(id = "who5")

        // then
        assertThat(result.isFailure).isTrue()
    }

    private fun fileId(): String = requestMapper.mapId(
        request = QuestionnaireRequest.StudyFile(fileRef = StudyBundleFiles.Questionnaire.WHO5),
    )

    private fun eventId(
        event: Event,
        completesEvent: Boolean,
    ): String = requestMapper.mapId(
        request = QuestionnaireRequest.ScheduledEvent(
            taskId = event.task.id,
            occurrenceStartMillis = event.occurrence.start.toEpochMilli(),
            completesEvent = completesEvent,
        ),
    )
}
