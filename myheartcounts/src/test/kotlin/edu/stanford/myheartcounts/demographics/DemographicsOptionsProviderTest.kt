//
// This source file is part of the My Heart Counts Android open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package edu.stanford.myheartcounts.demographics

import com.google.common.truth.Truth.assertThat
import edu.stanford.myheartcounts.MHCStrings
import edu.stanford.myheartcounts.MHCVariantStrings
import org.grovealliance.ui.StringResource
import org.junit.Test

class DemographicsOptionsProviderTest {

    private val provider = DemographicsOptionsProviderImpl()

    @Test
    fun `labels the stage of change options by title`() {
        // when
        val titles = provider.options(field = DemographicsField.StageOfChange).map { it.title }

        // then
        assertThat(titles.first()).isEqualTo(
            StringResource(MHCStrings.demographics_stage_of_change_a_title),
        )
        assertThat(titles.last()).isEqualTo(
            StringResource(MHCStrings.demographics_stage_of_change_i_title),
        )
    }

    @Test
    fun `titles comorbidities and the stage of change for the participant's study variant`() {
        // when
        val comorbidities = provider.title(field = DemographicsField.Comorbidities)
        val stageOfChange = provider.title(field = DemographicsField.StageOfChange)

        // then
        assertThat(comorbidities).isEqualTo(
            MHCVariantStrings.demographics_field_comorbidities,
        )
        assertThat(stageOfChange).isEqualTo(
            MHCVariantStrings.demographics_field_stageofchange,
        )
    }
}
