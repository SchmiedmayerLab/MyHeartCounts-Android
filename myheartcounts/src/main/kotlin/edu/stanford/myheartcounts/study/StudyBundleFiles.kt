//
// This source file is part of the My Heart Counts Android open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package edu.stanford.myheartcounts.study

import org.grovealliance.studydefinition.FileReference

/**
 * The study bundle files the app reads by name rather than through the study definition. Renaming a
 * file in the study definitions requires changing it here.
 */
object StudyBundleFiles {

    /**
     * Documents stored next to the consent.
     */
    object Consent {
        val PARTICIPANT_INFORMATION = markdown(category = FileReference.Category.consent, filename = "ParticipantInformation")
        val PRIVACY_NOTICE = markdown(category = FileReference.Category.consent, filename = "PrivacyNotice")
        val WITHDRAWAL_FORM = markdown(category = FileReference.Category.consent, filename = "Withdrawal")
    }

    /**
     * Questionnaires started from the Heart Health dashboard.
     */
    object Questionnaire {
        val DIET = json(category = FileReference.Category.questionnaire, filename = "Diet")
        val WHO5 = json(category = FileReference.Category.questionnaire, filename = "WHO5")
        val NICOTINE_EXPOSURE = json(category = FileReference.Category.questionnaire, filename = "NicotineExposure")
    }

    /**
     * Explanations of the Heart Health score and of each of its components.
     */
    object HeartHealthExplainer {
        private val CATEGORY = FileReference.Category(rawValue = "hhdExplainer")

        val SCORE = markdown(category = CATEGORY, filename = "LearnMore")
        val EXERCISE_MINUTES = markdown(category = CATEGORY, filename = "ExerciseMinutes")
        val STEP_COUNT = markdown(category = CATEGORY, filename = "StepCount")
        val SLEEP = markdown(category = CATEGORY, filename = "Sleep")
        val DIET_SCORE = markdown(category = CATEGORY, filename = "DietScore")
        val MENTAL_WELLBEING = markdown(category = CATEGORY, filename = "MentalWellbeing")
        val BLOOD_PRESSURE = markdown(category = CATEGORY, filename = "BloodPressure")
        val BLOOD_LIPIDS = markdown(category = CATEGORY, filename = "BloodLipids")
        val BLOOD_GLUCOSE = markdown(category = CATEGORY, filename = "BloodGlucose")
        val BMI = markdown(category = CATEGORY, filename = "BMI")
        val NICOTINE_EXPOSURE = markdown(category = CATEGORY, filename = "NicotineExposure")
    }

    private fun markdown(category: FileReference.Category, filename: String) = FileReference(
        category = category,
        filename = filename,
        fileExtension = "md",
    )

    private fun json(category: FileReference.Category, filename: String) = FileReference(
        category = category,
        filename = filename,
        fileExtension = "json",
    )
}
