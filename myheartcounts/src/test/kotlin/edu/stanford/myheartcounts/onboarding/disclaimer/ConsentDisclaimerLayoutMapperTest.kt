//
// This source file is part of the My Heart Counts Android open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package edu.stanford.myheartcounts.onboarding.disclaimer

import com.google.common.truth.Truth.assertThat
import edu.stanford.myheartcounts.MHCStrings
import edu.stanford.myheartcounts.MHCVariantStrings
import edu.stanford.myheartcounts.onboarding.OnboardingAction
import edu.stanford.myheartcounts.onboarding.OnboardingAnswers
import edu.stanford.myheartcounts.onboarding.OnboardingStep
import edu.stanford.myheartcounts.onboarding.OnboardingStepInput
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.grovealliance.health.HealthConnectAvailability
import org.grovealliance.ui.ActionSource
import org.grovealliance.ui.StringResource
import org.junit.Test

class ConsentDisclaimerLayoutMapperTest {

    private val pushedActions = mutableListOf<OnboardingAction>()
    private val mapper = ConsentDisclaimerLayoutMapperImpl()

    @Test
    fun `words the study overview for the participant's study variant`() {
        // when
        val layout = mapper.map(input = input(step = OnboardingStep.StudyOverview))

        // then
        assertThat(layout.header?.subtitle).isEqualTo(
            MHCVariantStrings.onboarding_study_overview_subtitle,
        )
    }

    @Test
    fun `words the data collection for the participant's study variant`() {
        // when
        val layout = mapper.map(input = input(step = OnboardingStep.DataCollection))

        // then
        assertThat(layout.header?.subtitle).isEqualTo(
            MHCVariantStrings.onboarding_data_collection_subtitle,
        )
    }

    @Test
    fun `explains the risks and benefits for the participant's study variant`() = runTest {
        // given
        val layout = mapper.map(input = input(step = OnboardingStep.RisksAndBenefits))

        // when
        layout.footer?.secondaryButton?.action?.invoke()

        // then
        assertThat(pushedActions).containsExactly(
            OnboardingAction.ShowLearnMore(
                title = StringResource(MHCStrings.onboarding_risks_benefits_title),
                content = MHCVariantStrings.onboarding_risks_benefits_learn_more,
            ),
        )
    }

    @Test
    fun `words the trial component the same for every study variant`() {
        // when
        val layout = mapper.map(input = input(step = OnboardingStep.TrialComponent))

        // then
        assertThat(layout.header?.subtitle).isEqualTo(StringResource(MHCStrings.onboarding_trial_component_subtitle))
    }

    private fun input(step: OnboardingStep) = OnboardingStepInput(
        step = step,
        scope = TestScope(),
        advance = {},
        answers = MutableStateFlow(OnboardingAnswers.default),
        waitlistEmail = MutableStateFlow(""),
        countries = emptyList(),
        healthConnectAvailability = HealthConnectAvailability.Available,
        isDemographicsComplete = MutableStateFlow(false),
        participantInformation = MutableStateFlow(null),
        studyLoadFailure = null,
        actionSink = ActionSource<OnboardingAction> { pushedActions.add(it) }.sink<OnboardingAction>(),
    )
}
