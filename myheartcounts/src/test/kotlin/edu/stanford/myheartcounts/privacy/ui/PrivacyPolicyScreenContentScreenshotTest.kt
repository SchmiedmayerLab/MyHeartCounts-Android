//
// This source file is part of the My Heart Counts Android open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package edu.stanford.myheartcounts.privacy.ui

import edu.stanford.myheartcounts.MHCStrings
import edu.stanford.myheartcounts.privacy.PrivacyPolicyScreenState
import edu.stanford.myheartcounts.ui.MarkdownDocumentLayout
import kotlinx.coroutines.flow.MutableStateFlow
import org.grovealliance.markdown.MarkdownDocument
import org.grovealliance.testing.screenshot.ScreenshotTest
import org.grovealliance.ui.AsyncTextButton
import org.grovealliance.ui.GroveErrorLayout
import org.grovealliance.ui.GroveScaffoldState
import org.grovealliance.ui.StringResource
import org.grovealliance.ui.groveAppBar
import org.junit.Test

class PrivacyPolicyScreenContentScreenshotTest : ScreenshotTest() {
    private val base = PrivacyPolicyScreenContent(
        scaffoldState = GroveScaffoldState(
            appBar = groveAppBar {
                title(resId = MHCStrings.privacy_policy_title)
                close {}
            },
        ),
        state = MutableStateFlow(
            PrivacyPolicyScreenState.Content(
                layout = MarkdownDocumentLayout(
                    document = MarkdownDocument.process(
                        text = """
                        # Privacy Notice
                        This notice explains how the study collects, uses and protects your personal data.

                        ## What we collect
                        - Health data you allow the app to read.
                        - Your answers to surveys and questionnaires.

                        ## Your rights
                        You can withdraw from the study at any time, as described in your consent.
                        """.trimIndent(),
                    ),
                    header = null,
                ),
            ),
        ),
    )

    @Test
    fun `PrivacyPolicyScreenContent notice`() {
        // when / then
        screenshot { base.Content() }
    }

    @Test
    fun `PrivacyPolicyScreenContent loading`() {
        // given
        val content = base.copy(state = MutableStateFlow(PrivacyPolicyScreenState.Loading))

        // when / then
        screenshot { content.Content() }
    }

    @Test
    fun `PrivacyPolicyScreenContent error`() {
        // given
        val content = base.copy(
            state = MutableStateFlow(
                PrivacyPolicyScreenState.Error(
                    layout = GroveErrorLayout(
                        title = StringResource(MHCStrings.privacy_policy_error_title),
                        message = StringResource(MHCStrings.privacy_policy_error_message),
                        primaryButton = AsyncTextButton(
                            title = StringResource(MHCStrings.privacy_policy_retry),
                            action = {},
                        ),
                    ),
                ),
            ),
        )

        // when / then
        screenshot { content.Content() }
    }
}
