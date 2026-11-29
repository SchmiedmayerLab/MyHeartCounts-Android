//
// This source file is part of the My Heart Counts Android open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package edu.stanford.myheartcounts.onboarding.disclaimer

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.DirectionsRun
import androidx.compose.material.icons.outlined.AssignmentTurnedIn
import androidx.compose.material.icons.outlined.Balance
import androidx.compose.material.icons.outlined.Security
import androidx.compose.ui.graphics.vector.ImageVector
import edu.stanford.myheartcounts.MHCStrings
import edu.stanford.myheartcounts.MHCVariantStrings
import edu.stanford.myheartcounts.onboarding.OnboardingAction
import edu.stanford.myheartcounts.onboarding.OnboardingStep
import edu.stanford.myheartcounts.onboarding.OnboardingStepInput
import org.grovealliance.onboarding.OnboardingActions
import org.grovealliance.onboarding.OnboardingInformation
import org.grovealliance.onboarding.OnboardingLayout
import org.grovealliance.onboarding.OnboardingTitle
import org.grovealliance.ui.AsyncTextButton
import org.grovealliance.ui.ImageResource
import org.grovealliance.ui.StringResource
import org.grovealliance.ui.theme.Colors

/**
 * Builds the information pages shown before the consent: the study overview, the trial component,
 * data collection, and risks and benefits, each worded for the participant's study variant.
 */
interface ConsentDisclaimerLayoutMapper {

    /**
     * The page of [OnboardingStepInput.step]; any step other than the trial component, data
     * collection, or risks and benefits gets the study overview.
     */
    fun map(input: OnboardingStepInput): OnboardingLayout
}

/**
 * Default [ConsentDisclaimerLayoutMapper] implementation.
 */
class ConsentDisclaimerLayoutMapperImpl : ConsentDisclaimerLayoutMapper {

    override fun map(input: OnboardingStepInput): OnboardingLayout = when (input.step) {
        OnboardingStep.TrialComponent -> page(
            input = input,
            icon = Icons.AutoMirrored.Outlined.DirectionsRun,
            title = MHCStrings.onboarding_trial_component_title,
            subtitle = StringResource(MHCStrings.onboarding_trial_component_subtitle),
            learnMore = StringResource(MHCStrings.onboarding_trial_component_learn_more),
        )
        OnboardingStep.DataCollection -> page(
            input = input,
            icon = Icons.Outlined.Security,
            title = MHCStrings.onboarding_data_collection_title,
            subtitle = MHCVariantStrings.onboarding_data_collection_subtitle,
            learnMore = MHCVariantStrings.onboarding_data_collection_learn_more,
        )
        OnboardingStep.RisksAndBenefits -> page(
            input = input,
            icon = Icons.Outlined.Balance,
            title = MHCStrings.onboarding_risks_benefits_title,
            subtitle = StringResource(MHCStrings.onboarding_risks_benefits_subtitle),
            learnMore = MHCVariantStrings.onboarding_risks_benefits_learn_more,
        )
        else -> page(
            input = input,
            icon = Icons.Outlined.AssignmentTurnedIn,
            title = MHCStrings.onboarding_study_overview_title,
            subtitle = MHCVariantStrings.onboarding_study_overview_subtitle,
            learnMore = MHCVariantStrings.onboarding_study_overview_learn_more,
        )
    }

    private fun page(
        input: OnboardingStepInput,
        icon: ImageVector,
        @StringRes title: Int,
        subtitle: StringResource,
        learnMore: StringResource,
    ): OnboardingLayout = OnboardingLayout(
        header = OnboardingTitle(
            icon = ImageResource(image = icon),
            title = StringResource(title),
            subtitle = subtitle,
        ),
        content = OnboardingInformation(areas = emptyList()),
        footer = OnboardingActions(
            primaryButton = AsyncTextButton(
                title = StringResource(MHCStrings.onboarding_continue),
                coroutineScope = { input.scope },
                action = { input.advance(input.step) },
            ),
            secondaryButton = AsyncTextButton(
                title = StringResource(MHCStrings.onboarding_learn_more),
                containerColor = { Colors.transparent },
                textColor = { Colors.primary },
                action = {
                    input.push(
                        OnboardingAction.ShowLearnMore(
                            title = StringResource(title),
                            content = learnMore,
                        ),
                    )
                },
            ),
        ),
    )
}
