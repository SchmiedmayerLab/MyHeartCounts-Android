//
// This source file is part of the My Heart Counts Android open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package edu.stanford.myheartcounts.onboarding.participantinformation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Description
import edu.stanford.myheartcounts.MHCStrings
import edu.stanford.myheartcounts.onboarding.OnboardingStepInput
import edu.stanford.myheartcounts.onboarding.participantinformation.ui.ParticipantInformationLayout
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import org.grovealliance.onboarding.OnboardingActions
import org.grovealliance.onboarding.OnboardingTitle
import org.grovealliance.ui.AsyncTextButton
import org.grovealliance.ui.ImageResource
import org.grovealliance.ui.StringResource

/**
 * Builds the participant information step, which shows the sheet and the privacy notice and
 * continues to the consent.
 */
interface ParticipantInformationLayoutMapper {
    fun map(input: OnboardingStepInput): ParticipantInformationLayout
}

/**
 * Default [ParticipantInformationLayoutMapper] implementation.
 */
class ParticipantInformationLayoutMapperImpl : ParticipantInformationLayoutMapper {

    override fun map(input: OnboardingStepInput): ParticipantInformationLayout = ParticipantInformationLayout(
        header = OnboardingTitle(
            icon = ImageResource(image = Icons.Outlined.Description),
            title = StringResource(MHCStrings.onboarding_participant_information_title),
        ),
        documents = input.participantInformation
            .map { it.documents() }
            .stateIn(
                scope = input.scope,
                started = SharingStarted.WhileSubscribed(),
                initialValue = input.participantInformation.value.documents(),
            ),
        footer = OnboardingActions(
            primaryButton = AsyncTextButton(
                title = StringResource(MHCStrings.onboarding_continue),
                coroutineScope = { input.scope },
                action = { input.advance(input.step) },
            ),
        ),
    )

    private fun ParticipantInformation?.documents() = listOfNotNull(this?.sheet, this?.privacyNotice)
}
