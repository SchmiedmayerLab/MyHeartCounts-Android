//
// This source file is part of the My Heart Counts Android open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package edu.stanford.myheartcounts.onboarding.participantinformation.ui

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Description
import edu.stanford.myheartcounts.MHCStrings
import kotlinx.coroutines.flow.MutableStateFlow
import org.grovealliance.markdown.MarkdownDocument
import org.grovealliance.onboarding.OnboardingActions
import org.grovealliance.onboarding.OnboardingTitle
import org.grovealliance.testing.screenshot.ScreenshotTest
import org.grovealliance.ui.AsyncTextButton
import org.grovealliance.ui.ImageResource
import org.grovealliance.ui.StringResource
import org.junit.Test

class ParticipantInformationLayoutScreenshotTest : ScreenshotTest() {
    private val base = ParticipantInformationLayout(
        header = OnboardingTitle(
            icon = ImageResource(image = Icons.Outlined.Description),
            title = StringResource(MHCStrings.onboarding_participant_information_title),
        ),
        documents = MutableStateFlow(
            listOf(
                MarkdownDocument.process(
                    text = """
                    ## Why are we doing this study?
                    The study looks at how everyday activity relates to heart health.

                    ## What will happen if I take part?
                    - You answer short surveys in the app.
                    - The app reads the health data you allow it to.
                    """.trimIndent(),
                ),
                MarkdownDocument.process(
                    text = """
                    ## Privacy Notice
                    This notice explains how the study uses your personal data.
                    """.trimIndent(),
                ),
            ),
        ),
        footer = OnboardingActions(
            primaryButton = AsyncTextButton(
                title = StringResource(MHCStrings.onboarding_continue),
                action = {},
            ),
        ),
    )

    @Test
    fun `ParticipantInformationLayout sheet and privacy notice`() {
        // when / then
        screenshot { base.Content() }
    }
}
