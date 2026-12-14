//
// This source file is part of the My Heart Counts Android open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package edu.stanford.myheartcounts.dashboard.detail

import edu.stanford.myheartcounts.dashboard.HeartScoreComponent
import edu.stanford.myheartcounts.study.EnrolledStudyBundleProvider
import edu.stanford.myheartcounts.study.StudyBundleFiles
import org.grovealliance.core.coroutines.runCatchingAsync
import org.grovealliance.core.logging.groveLogger
import org.grovealliance.markdown.MarkdownDocument

/**
 * Reads the study's explanation of each factor of the heart health score.
 */
interface HeartScoreExplainerSource {

    /**
     * The explanation of [component] in the study's content locale, or `null` when the study provides
     * none or it cannot be read.
     */
    suspend fun document(component: HeartScoreComponent): MarkdownDocument?
}

/**
 * Reads the explanations from the `hhdExplainer` files of the study bundle of the participant's
 * enrollment.
 */
class HeartScoreExplainerSourceImpl(
    private val enrolledStudyBundleProvider: EnrolledStudyBundleProvider,
) : HeartScoreExplainerSource {
    private val logger by groveLogger()

    override suspend fun document(component: HeartScoreComponent): MarkdownDocument? = runCatchingAsync {
        val healthExplainer = StudyBundleFiles.HeartHealthExplainer
        val fileRef = when (component) {
            HeartScoreComponent.ExerciseMinutes -> healthExplainer.EXERCISE_MINUTES
            HeartScoreComponent.StepCount -> healthExplainer.STEP_COUNT
            HeartScoreComponent.Sleep -> healthExplainer.SLEEP
            HeartScoreComponent.Diet -> healthExplainer.DIET_SCORE
            HeartScoreComponent.MentalWellbeing -> healthExplainer.MENTAL_WELLBEING
            HeartScoreComponent.BloodPressure -> healthExplainer.BLOOD_PRESSURE
            HeartScoreComponent.BloodLipids -> healthExplainer.BLOOD_LIPIDS
            HeartScoreComponent.BloodGlucose -> healthExplainer.BLOOD_GLUCOSE
            HeartScoreComponent.BodyMassIndex -> healthExplainer.BMI
            HeartScoreComponent.NicotineExposure -> healthExplainer.NICOTINE_EXPOSURE
        }
        enrolledStudyBundleProvider.resolve(fileRef = fileRef).getOrThrow()?.let { MarkdownDocument.process(text = it) }
    }.onFailure { logger.w(it) { "The component explanation is unavailable" } }.getOrNull()
}
