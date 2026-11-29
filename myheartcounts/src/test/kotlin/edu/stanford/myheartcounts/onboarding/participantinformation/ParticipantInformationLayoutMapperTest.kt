//
// This source file is part of the My Heart Counts Android open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package edu.stanford.myheartcounts.onboarding.participantinformation

import com.google.common.truth.Truth.assertThat
import edu.stanford.myheartcounts.onboarding.OnboardingAction
import edu.stanford.myheartcounts.onboarding.OnboardingAnswers
import edu.stanford.myheartcounts.onboarding.OnboardingStep
import edu.stanford.myheartcounts.onboarding.OnboardingStepInput
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest
import org.grovealliance.health.HealthConnectAvailability
import org.grovealliance.markdown.MarkdownDocument
import org.grovealliance.ui.ActionSource
import org.junit.Test

class ParticipantInformationLayoutMapperTest {

    private val advancedSteps = mutableListOf<OnboardingStep>()
    private val sheet = MarkdownDocument.process(text = "## Participant Information Sheet")
    private val notice = MarkdownDocument.process(text = "## Privacy Notice")
    private val participantInformation = MutableStateFlow<ParticipantInformation?>(
        ParticipantInformation(
            sheet = sheet,
            privacyNotice = notice,
        ),
    )

    @Test
    fun `shows the sheet followed by the privacy notice`() = runTest {
        // given
        val layout = mapper().map(input = input(scope = backgroundScope))

        // when
        val documents = layout.documents.value

        // then
        assertThat(documents).containsExactly(sheet, notice).inOrder()
    }

    @Test
    fun `continues from the participant information step`() = runTest {
        // given
        val layout = mapper().map(input = input(scope = backgroundScope))

        // when
        layout.footer.primaryButton.action()

        // then
        assertThat(advancedSteps).containsExactly(OnboardingStep.ParticipantInformation)
    }

    private fun mapper() = ParticipantInformationLayoutMapperImpl()

    private fun input(scope: CoroutineScope) = OnboardingStepInput(
        step = OnboardingStep.ParticipantInformation,
        scope = scope,
        advance = { advancedSteps.add(it) },
        answers = MutableStateFlow(OnboardingAnswers.default),
        waitlistEmail = MutableStateFlow(""),
        countries = emptyList(),
        healthConnectAvailability = HealthConnectAvailability.Available,
        isDemographicsComplete = MutableStateFlow(false),
        participantInformation = participantInformation,
        studyLoadFailure = null,
        actionSink = ActionSource<OnboardingAction> {}.sink<OnboardingAction>(),
    )
}
