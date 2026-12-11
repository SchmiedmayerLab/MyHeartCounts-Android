//
// This source file is part of the My Heart Counts Android open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package edu.stanford.myheartcounts.task.ui

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import org.grovealliance.markdown.MarkdownDocument
import org.grovealliance.markdown.MarkdownDocumentView
import org.grovealliance.ui.ComposableContent
import org.grovealliance.ui.StringResource
import org.grovealliance.ui.theme.GroveTheme
import org.grovealliance.ui.theme.ThemePreviews

/**
 * The Markdown [text] in a scrolling list filling the available space.
 */
data class MarkdownTextLayout(
    val text: StringResource,
) : ComposableContent {

    @Composable
    override fun Content(modifier: Modifier) {
        val markdown = text.text()
        val document = remember(markdown) { MarkdownDocument.process(text = markdown) }
        MarkdownDocumentView(
            document = document,
            modifier = modifier.fillMaxSize(),
        )
    }
}

private class MarkdownTextLayoutPreviewProvider : PreviewParameterProvider<MarkdownTextLayout> {
    private val base = MarkdownTextLayout(
        text = StringResource(
            text = """
            ## Taking an ECG with Your Watch
            Some smartwatches can record an electrocardiogram (ECG) to check your heart rhythm.

            Once you have recorded your ECG, choose Mark as Complete.
            """.trimIndent(),
        ),
    )
    override val values = sequenceOf(
        base,
        base.copy(text = StringResource(text = "A single paragraph without a heading.")),
    )
}

@ThemePreviews
@Composable
private fun Preview(@PreviewParameter(MarkdownTextLayoutPreviewProvider::class) content: MarkdownTextLayout) {
    GroveTheme { content.Content() }
}
