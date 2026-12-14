//
// This source file is part of the My Heart Counts Android open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package edu.stanford.myheartcounts.consentrenewal.ui

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Draw
import edu.stanford.myheartcounts.MHCStrings
import edu.stanford.myheartcounts.consentrenewal.ConsentRenewalScreenState
import edu.stanford.myheartcounts.consentrenewal.ConsentRenewalStep
import kotlinx.coroutines.flow.MutableStateFlow
import org.grovealliance.onboarding.OnboardingActions
import org.grovealliance.onboarding.OnboardingInformation
import org.grovealliance.onboarding.OnboardingLayout
import org.grovealliance.onboarding.OnboardingTitle
import org.grovealliance.testing.screenshot.ScreenshotTest
import org.grovealliance.ui.AsyncTextButton
import org.grovealliance.ui.GroveAppBar
import org.grovealliance.ui.GroveScaffoldState
import org.grovealliance.ui.ImageResource
import org.grovealliance.ui.StringResource
import org.junit.Test

class ConsentRenewalScreenshotTest : ScreenshotTest() {
    private val base = ConsentRenewalScreenContent(
        scaffoldState = GroveScaffoldState(appBar = GroveAppBar.Empty),
        state = MutableStateFlow(
            ConsentRenewalScreenState.Content(
                step = ConsentRenewalStep.Explainer,
                layout = OnboardingLayout(
                    header = OnboardingTitle(
                        icon = ImageResource(image = Icons.Outlined.Draw),
                        title = StringResource(MHCStrings.consent_renewal_title),
                        subtitle = StringResource(MHCStrings.consent_renewal_message_with_date, "Jan 1, 2026, 9:41 AM"),
                    ),
                    content = OnboardingInformation(areas = emptyList()),
                    footer = OnboardingActions(
                        primaryButton = AsyncTextButton(
                            title = StringResource(MHCStrings.onboarding_continue),
                            action = {},
                        ),
                    ),
                ),
            ),
        ),
        onBack = {},
    )

    @Test
    fun `ConsentRenewalScreen explainer`() {
        // when / then
        screenshot { base.Content() }
    }
}
