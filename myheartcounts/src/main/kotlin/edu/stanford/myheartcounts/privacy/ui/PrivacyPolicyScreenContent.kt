//
// This source file is part of the My Heart Counts Android open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package edu.stanford.myheartcounts.privacy.ui

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import edu.stanford.myheartcounts.privacy.PrivacyPolicyScreenState
import edu.stanford.myheartcounts.ui.MarkdownDocumentLayout
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import org.grovealliance.markdown.MarkdownDocument
import org.grovealliance.ui.AnimatedContent
import org.grovealliance.ui.AsyncTextButton
import org.grovealliance.ui.ComposableContent
import org.grovealliance.ui.GroveErrorLayout
import org.grovealliance.ui.GroveScaffold
import org.grovealliance.ui.GroveScaffoldState
import org.grovealliance.ui.StringResource
import org.grovealliance.ui.groveAppBar
import org.grovealliance.ui.theme.GroveTheme
import org.grovealliance.ui.theme.ThemePreviews

/**
 * The privacy policy screen: the layout of its current [state] beneath its app bar.
 */
data class PrivacyPolicyScreenContent(
    val scaffoldState: GroveScaffoldState,
    val state: StateFlow<PrivacyPolicyScreenState>,
) : ComposableContent {

    @Composable
    override fun Content(modifier: Modifier) {
        val state by state.collectAsStateWithLifecycle()
        GroveScaffold(state = scaffoldState) {
            state.layout.AnimatedContent(modifier = modifier.fillMaxSize())
        }
    }
}

private class PrivacyPolicyScreenContentPreviewProvider : PreviewParameterProvider<PrivacyPolicyScreenContent> {
    private val base = PrivacyPolicyScreenContent(
        scaffoldState = GroveScaffoldState(
            appBar = groveAppBar {
                title(StringResource("Privacy Policy"))
                close {}
            },
        ),
        state = MutableStateFlow(
            PrivacyPolicyScreenState.Content(
                layout = MarkdownDocumentLayout(
                    document = MarkdownDocument.process(
                        text = """
                        ## Privacy Notice
                        This notice explains how the study uses your personal data.
                        """.trimIndent(),
                    ),
                    header = null,
                ),
            ),
        ),
    )
    override val values = sequenceOf(
        base,
        base.copy(state = MutableStateFlow(PrivacyPolicyScreenState.Loading)),
        base.copy(
            state = MutableStateFlow(
                PrivacyPolicyScreenState.Error(
                    layout = GroveErrorLayout(
                        title = StringResource("Privacy Policy Unavailable"),
                        message = StringResource("The privacy policy couldn't be loaded. Please try again."),
                        primaryButton = AsyncTextButton(
                            title = StringResource("Try Again"),
                            action = {},
                        ),
                    ),
                ),
            ),
        ),
    )
}

@ThemePreviews
@Composable
private fun Preview(
    @PreviewParameter(PrivacyPolicyScreenContentPreviewProvider::class) content: PrivacyPolicyScreenContent,
) {
    GroveTheme { content.Content() }
}
