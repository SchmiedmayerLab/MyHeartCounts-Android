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
import edu.stanford.myheartcounts.task.QuestionnaireRequest
import edu.stanford.myheartcounts.task.QuestionnaireRequestMapper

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
     * Opens the way to add data for [component].
     */
    fun addData(component: HeartScoreComponent)
}

/**
 * Default [HeartScoreDataEntry] implementation.
 */
class HeartScoreDataEntryImpl(
    private val navigator: Navigator,
    private val requestMapper: QuestionnaireRequestMapper,
) : HeartScoreDataEntry {

    override fun canAddData(component: HeartScoreComponent): Boolean = component !in COLLECTED_COMPONENTS

    override fun addData(component: HeartScoreComponent) {
        val questionnaire = when (component) {
            HeartScoreComponent.Diet -> StudyBundleFiles.Questionnaire.DIET
            HeartScoreComponent.MentalWellbeing -> StudyBundleFiles.Questionnaire.WHO5
            HeartScoreComponent.NicotineExposure -> StudyBundleFiles.Questionnaire.NICOTINE_EXPOSURE
            else -> null
        }
        val route = questionnaire
            ?.let { requestMapper.mapId(request = QuestionnaireRequest.StudyFile(fileRef = it)) }
            ?.let { MHCRoute.Questionnaire(questionnaireId = it) }
            ?: MHCRoute.HeartScoreEntry(component = component)
        navigator.push(event = NavigationEvent.NavigateTo(route = route))
    }

    private companion object {
        val COLLECTED_COMPONENTS = setOf(
            HeartScoreComponent.ExerciseMinutes,
            HeartScoreComponent.StepCount,
            HeartScoreComponent.Sleep,
        )
    }
}
