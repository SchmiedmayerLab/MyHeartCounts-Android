//
// This source file is part of the My Heart Counts Android open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package edu.stanford.myheartcounts.onboarding.participantinformation.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Description
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import org.grovealliance.markdown.MarkdownBlockView
import org.grovealliance.markdown.MarkdownDocument
import org.grovealliance.onboarding.OnboardingActions
import org.grovealliance.onboarding.OnboardingTitle
import org.grovealliance.ui.AsyncTextButton
import org.grovealliance.ui.ComposableContent
import org.grovealliance.ui.ImageResource
import org.grovealliance.ui.StringResource
import org.grovealliance.ui.theme.GroveTheme
import org.grovealliance.ui.theme.Spacings
import org.grovealliance.ui.theme.ThemePreviews

/**
 * An onboarding page showing [header], then each of [documents] in order, scrolling above [footer].
 */
data class ParticipantInformationLayout(
    val header: OnboardingTitle,
    val documents: StateFlow<List<MarkdownDocument>>,
    val footer: OnboardingActions,
) : ComposableContent {

    @Composable
    override fun Content(modifier: Modifier) {
        val documents by documents.collectAsStateWithLifecycle()
        Column(modifier = modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(Spacings.medium),
                verticalArrangement = Arrangement.spacedBy(Spacings.medium),
            ) {
                header.Content()
                documents.forEach { document ->
                    document.blocks.forEach { block -> MarkdownBlockView(block = block) }
                }
            }
            footer.Content(
                modifier = Modifier
                    .padding(horizontal = Spacings.medium)
                    .padding(bottom = Spacings.medium),
            )
        }
    }
}

private class ParticipantInformationLayoutPreviewProvider : PreviewParameterProvider<ParticipantInformationLayout> {
    private val base = ParticipantInformationLayout(
        header = OnboardingTitle(
            icon = ImageResource(image = Icons.Outlined.Description),
            title = StringResource("Participant Information Sheet"),
        ),
        documents = MutableStateFlow(
            listOf(
                MarkdownDocument.process(
                    text = """
                    ## Why are we doing this study?
                    The study looks at how everyday activity relates to heart health.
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
                title = StringResource("Continue"),
                action = {},
            ),
        ),
    )
    override val values = sequenceOf(base)
}

@ThemePreviews
@Composable
private fun Preview(
    @PreviewParameter(ParticipantInformationLayoutPreviewProvider::class) content: ParticipantInformationLayout,
) {
    GroveTheme { content.Content() }
}
