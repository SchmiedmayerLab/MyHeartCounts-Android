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
import edu.stanford.myheartcounts.study.StudyBundleFiles
import edu.stanford.myheartcounts.task.QuestionnaireRequest
import edu.stanford.myheartcounts.task.QuestionnaireRequestMapperImpl
import org.junit.Test

class HeartScoreDataEntryTest {

    private val navigator = FakeNavigator()
    private val requestMapper = QuestionnaireRequestMapperImpl()
    private val dataEntry = HeartScoreDataEntryImpl(
        navigator = navigator,
        requestMapper = requestMapper,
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
    fun `opens the entry form for a measurement`() {
        // when
        dataEntry.addData(component = HeartScoreComponent.BloodPressure)

        // then
        assertThat(navigator.pushedEvents).containsExactly(
            NavigationEvent.NavigateTo(route = MHCRoute.HeartScoreEntry(component = HeartScoreComponent.BloodPressure)),
        )
    }

    @Test
    fun `opens the questionnaire of a factor scored from one`() {
        // when
        dataEntry.addData(component = HeartScoreComponent.NicotineExposure)

        // then
        val id = requestMapper.mapId(
            request = QuestionnaireRequest.StudyFile(fileRef = StudyBundleFiles.Questionnaire.NICOTINE_EXPOSURE),
        )
        assertThat(navigator.pushedEvents).containsExactly(
            NavigationEvent.NavigateTo(route = MHCRoute.Questionnaire(questionnaireId = id)),
        )
    }
}
