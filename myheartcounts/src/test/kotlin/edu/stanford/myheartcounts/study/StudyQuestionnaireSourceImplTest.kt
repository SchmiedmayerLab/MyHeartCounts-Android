//
// This source file is part of the My Heart Counts Android open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package edu.stanford.myheartcounts.study

import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.runTest
import org.grovealliance.foundation.fixtures.UUIDFixtures
import org.grovealliance.questionnaire.FakeQuestionnaireJson
import org.grovealliance.questionnaire.fixtures.QuestionnaireFixtures
import org.grovealliance.scheduler.Event
import org.grovealliance.scheduler.TaskContext
import org.grovealliance.scheduler.fixtures.EventFixtures
import org.grovealliance.scheduler.fixtures.TaskFixtures
import org.grovealliance.study.ScheduledTaskActionKey
import org.grovealliance.study.StudyContextKey
import org.grovealliance.study.fixtures.ScheduledTaskActionFixtures
import org.grovealliance.study.fixtures.StudyContextFixtures
import org.grovealliance.studydefinition.FileReference
import org.grovealliance.studydefinition.fixtures.ComponentFixtures
import org.grovealliance.studydefinition.fixtures.FileReferenceFixtures
import org.grovealliance.studydefinition.fixtures.StudyBundleFixtures
import org.junit.Before
import org.junit.Test
import java.io.File

class StudyQuestionnaireSourceImplTest {

    private val enrollmentId = UUIDFixtures.repeating('e')
    private val bundle = StudyBundleFixtures.exampleBundle()
    private val dailyCheckIn = FileReferenceFixtures.create(
        category = FileReference.Category.questionnaire,
        filename = "daily-checkin",
        fileExtension = "json",
    )
    private val questionnaire = QuestionnaireFixtures.create()
    private val enrolledStudyBundleProvider = FakeEnrolledStudyBundleProvider()
    private val questionnaireJson = FakeQuestionnaireJson()
    private val source = StudyQuestionnaireSourceImpl(
        enrolledStudyBundleProvider = enrolledStudyBundleProvider,
        ioDispatcher = Dispatchers.Unconfined,
        questionnaireJson = questionnaireJson,
    )

    @Before
    fun setup() {
        enrolledStudyBundleProvider.setBundle(bundle = Result.success(bundle))
        questionnaireJson.setQuestionnaire(questionnaire = Result.success(questionnaire))
    }

    @Test
    fun `reads an event's questionnaire from the study bundle of the enrollment that scheduled it`() = runTest {
        // when
        val result = source.questionnaire(event = event())

        // then
        assertThat(result.getOrNull()).isEqualTo(questionnaire)
        assertThat(enrolledStudyBundleProvider.requestedEnrollmentIds).containsExactly(enrollmentId)
        assertThat(questionnaireJson.decodedJson)
            .containsExactly(File(bundle.bundleDir, "questionnaire/daily-checkin+en-US.json").readText())
    }

    @Test
    fun `reads a questionnaire by its file from the study bundle of the participant's enrollment`() = runTest {
        // when
        val result = source.questionnaire(fileRef = dailyCheckIn)

        // then
        assertThat(result.getOrNull()).isEqualTo(questionnaire)
        assertThat(enrolledStudyBundleProvider.requestedEnrollmentIds).containsExactly(null)
    }

    @Test
    fun `fails when the study bundle holds no such questionnaire`() = runTest {
        // when
        val result = source.questionnaire(fileRef = dailyCheckIn.copy(filename = "missing"))

        // then
        assertThat(result.isFailure).isTrue()
        assertThat(questionnaireJson.decodedJson).isEmpty()
    }

    @Test
    fun `fails for an event that presents no questionnaire`() = runTest {
        // when
        val result = source.questionnaire(
            event = EventFixtures.create(
                task = TaskFixtures.create(
                    context = TaskContext().apply {
                        this[ScheduledTaskActionKey] = ScheduledTaskActionFixtures.createPresentInformational()
                    },
                ),
            ),
        )

        // then
        assertThat(result.isFailure).isTrue()
    }

    private fun event(): Event = EventFixtures.create(
        task = TaskFixtures.create(
            context = TaskContext().apply {
                this[ScheduledTaskActionKey] = ScheduledTaskActionFixtures.createAnswerQuestionnaire(
                    component = ComponentFixtures.createQuestionnaire(fileRef = dailyCheckIn),
                )
                this[StudyContextKey] = StudyContextFixtures.create(enrollmentId = enrollmentId)
            },
        ),
    )
}
