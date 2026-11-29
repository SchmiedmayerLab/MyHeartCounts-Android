//
// This source file is part of the My Heart Counts Android open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package edu.stanford.myheartcounts.dashboard.entry

import com.google.common.truth.Truth.assertThat
import edu.stanford.myheartcounts.dashboard.HeartScoreComponent
import edu.stanford.myheartcounts.navigation.FakeNavigator
import edu.stanford.myheartcounts.navigation.MHCRoute
import edu.stanford.myheartcounts.navigation.NavigationEvent
import edu.stanford.myheartcounts.study.FakeStudyQuestionnaireSource
import edu.stanford.myheartcounts.study.StudyQuestionnaire
import edu.stanford.myheartcounts.task.FakeTaskPerformer
import edu.stanford.myheartcounts.task.PerformableTask
import kotlinx.coroutines.test.runTest
import org.hl7.fhir.r4.model.Questionnaire
import org.junit.Test

class HeartScoreDataEntryTest {

    private val navigator = FakeNavigator()
    private val questionnaires = FakeStudyQuestionnaireSource()
    private val taskPerformer = FakeTaskPerformer()
    private val dataEntry = HeartScoreDataEntryImpl(
        navigator = navigator,
        questionnaires = questionnaires,
        taskPerformer = taskPerformer,
    )

    @Test
    fun `offers no data entry for factors collected from Health Connect`() {
        // when
        val collected = listOf(
            HeartScoreComponent.ExerciseMinutes,
            HeartScoreComponent.StepCount,
            HeartScoreComponent.Sleep,
        ).map { dataEntry.canAddData(component = it) }

        // then
        assertThat(collected).containsExactly(false, false, false)
        assertThat(dataEntry.canAddData(component = HeartScoreComponent.BloodPressure)).isTrue()
    }

    @Test
    fun `opens the entry form for a measurement`() = runTest {
        // when
        val result = dataEntry.addData(component = HeartScoreComponent.BloodPressure)

        // then
        assertThat(result.isSuccess).isTrue()
        assertThat(navigator.pushedEvents).containsExactly(
            NavigationEvent.NavigateTo(route = MHCRoute.HeartScoreEntry(component = HeartScoreComponent.BloodPressure)),
        )
    }

    @Test
    fun `answers the questionnaire of a factor scored from one`() = runTest {
        // given
        val questionnaire = StudyQuestionnaire.prepare(questionnaire = Questionnaire())
        questionnaires.setResult(result = Result.success(questionnaire))

        // when
        val result = dataEntry.addData(component = HeartScoreComponent.NicotineExposure)

        // then
        assertThat(result.isSuccess).isTrue()
        assertThat(taskPerformer.performedTasks).containsExactly(
            PerformableTask.AnswerQuestionnaire(questionnaire = questionnaire),
        )
    }

    @Test
    fun `fails when the questionnaire cannot be loaded`() = runTest {
        // given
        questionnaires.setResult(result = Result.failure(IllegalStateException("missing")))

        // when
        val result = dataEntry.addData(component = HeartScoreComponent.Diet)

        // then
        assertThat(result.isFailure).isTrue()
        assertThat(taskPerformer.performedTasks).isEmpty()
    }
}
