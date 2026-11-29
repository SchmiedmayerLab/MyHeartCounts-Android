//
// This source file is part of the My Heart Counts Android open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package edu.stanford.myheartcounts

import edu.stanford.myheartcounts.ui.VariantStringResource

/**
 * The app's texts that differ between the study variants, each shown in the wording of the
 * participant's variant. Named after the [MHCStrings] entry of the Stanford wording.
 */
object MHCVariantStrings {
    val onboarding_welcome_area_involvement = VariantStringResource(
        stanford = MHCStrings.onboarding_welcome_area_involvement,
        imperial = MHCStrings.onboarding_welcome_area_involvement_imperial,
    )
    val onboarding_study_overview_subtitle = VariantStringResource(
        stanford = MHCStrings.onboarding_study_overview_subtitle,
        imperial = MHCStrings.onboarding_study_overview_subtitle_imperial,
    )
    val onboarding_study_overview_learn_more = VariantStringResource(
        stanford = MHCStrings.onboarding_study_overview_learn_more,
        imperial = MHCStrings.onboarding_study_overview_learn_more_imperial,
    )
    val onboarding_data_collection_subtitle = VariantStringResource(
        stanford = MHCStrings.onboarding_data_collection_subtitle,
        imperial = MHCStrings.onboarding_data_collection_subtitle_imperial,
    )
    val onboarding_data_collection_learn_more = VariantStringResource(
        stanford = MHCStrings.onboarding_data_collection_learn_more,
        imperial = MHCStrings.onboarding_data_collection_learn_more_imperial,
    )
    val onboarding_risks_benefits_learn_more = VariantStringResource(
        stanford = MHCStrings.onboarding_risks_benefits_learn_more,
        imperial = MHCStrings.onboarding_risks_benefits_learn_more_imperial,
    )
    val comorbidities_title = VariantStringResource(
        stanford = MHCStrings.comorbidities_title,
        imperial = MHCStrings.comorbidities_title_imperial,
    )
    val demographics_field_comorbidities = VariantStringResource(
        stanford = MHCStrings.demographics_field_comorbidities,
        imperial = MHCStrings.demographics_field_comorbidities_imperial,
    )
    val demographics_field_stageofchange = VariantStringResource(
        stanford = MHCStrings.demographics_field_stageofchange,
        imperial = MHCStrings.demographics_field_stageofchange_imperial,
    )
}
