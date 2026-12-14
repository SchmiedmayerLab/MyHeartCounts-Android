//
// This source file is part of the My Heart Counts Android open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package edu.stanford.myheartcounts.overrides

import edu.stanford.myheartcounts.promptedactions.PromptedActionsFilter
import edu.stanford.myheartcounts.standard.MeasurementUnits
import edu.stanford.myheartcounts.study.StudyBundleOrigin

/**
 * Values that replace the app's usual behaviour where they are set.
 *
 * @property studyBundleOrigin Where the study bundle is taken from.
 * @property heightUnit The unit heights are entered in on the dashboard, instead of the one of the
 * participant's measurement system; `null` keeps that one.
 * @property weightUnit The unit weights are entered in on the dashboard, instead of the one of the
 * participant's measurement system; `null` keeps that one.
 * @property promptedActionsFilter Which pending prompted actions the Home tab suggests.
 */
data class AppOverrides(
    val studyBundleOrigin: StudyBundleOrigin,
    val heightUnit: MeasurementUnits.Height?,
    val weightUnit: MeasurementUnits.Weight?,
    val promptedActionsFilter: PromptedActionsFilter,
) {

    companion object {
        /**
         * Overrides nothing.
         */
        val NONE = AppOverrides(
            studyBundleOrigin = StudyBundleOrigin.Published,
            heightUnit = null,
            weightUnit = null,
            promptedActionsFilter = PromptedActionsFilter.None,
        )
    }
}
