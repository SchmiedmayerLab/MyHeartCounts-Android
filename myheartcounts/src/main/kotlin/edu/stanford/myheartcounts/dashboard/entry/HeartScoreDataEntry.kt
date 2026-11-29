//
// This source file is part of the My Heart Counts Android open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package edu.stanford.myheartcounts.dashboard.entry

import edu.stanford.myheartcounts.dashboard.HeartScoreComponent
import edu.stanford.myheartcounts.navigation.MHCRoute
import edu.stanford.myheartcounts.navigation.NavigationEvent
import edu.stanford.myheartcounts.navigation.Navigator
import edu.stanford.myheartcounts.study.StudyBundleFiles
import edu.stanford.myheartcounts.study.StudyQuestionnaireSource
import edu.stanford.myheartcounts.task.PerformableTask
import edu.stanford.myheartcounts.task.TaskPerformer

/**
 * Lets the participant add data for a factor of their heart health score: by answering its
 * questionnaire, or through the entry form for a measurement.
 */
interface HeartScoreDataEntry {

    /**
     * Whether the participant can add data for [component] themselves, rather than it being
     * collected from Health Connect only.
     */
    fun canAddData(component: HeartScoreComponent): Boolean

    /**
     * Opens the way to add data for [component]. Fails when its questionnaire cannot be loaded.
     */
    suspend fun addData(component: HeartScoreComponent): Result<Unit>
}

/**
 * Default [HeartScoreDataEntry] implementation.
 */
class HeartScoreDataEntryImpl(
    private val navigator: Navigator,
    private val questionnaires: StudyQuestionnaireSource,
    private val taskPerformer: TaskPerformer,
) : HeartScoreDataEntry {

    override fun canAddData(component: HeartScoreComponent): Boolean = component !in COLLECTED_COMPONENTS

    override suspend fun addData(component: HeartScoreComponent): Result<Unit> {
        val questionnaire = when (component) {
            HeartScoreComponent.Diet -> StudyBundleFiles.Questionnaire.DIET
            HeartScoreComponent.MentalWellbeing -> StudyBundleFiles.Questionnaire.WHO5
            HeartScoreComponent.NicotineExposure -> StudyBundleFiles.Questionnaire.NICOTINE_EXPOSURE
            else -> null
        }
        if (questionnaire == null) {
            navigator.push(event = NavigationEvent.NavigateTo(route = MHCRoute.HeartScoreEntry(component = component)))
            return Result.success(Unit)
        }
        return questionnaires.questionnaire(fileRef = questionnaire)
            .onSuccess { taskPerformer.perform(task = PerformableTask.AnswerQuestionnaire(questionnaire = it)) }
            .map { }
    }

    private companion object {
        val COLLECTED_COMPONENTS = setOf(
            HeartScoreComponent.ExerciseMinutes,
            HeartScoreComponent.StepCount,
            HeartScoreComponent.Sleep,
        )
    }
}
