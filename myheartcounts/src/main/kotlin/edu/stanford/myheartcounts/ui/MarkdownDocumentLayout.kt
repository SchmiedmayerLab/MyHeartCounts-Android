//
// This source file is part of the My Heart Counts Android open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package edu.stanford.myheartcounts.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.HorizontalDivider
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import org.grovealliance.markdown.MarkdownBlockView
import org.grovealliance.markdown.MarkdownDocument
import org.grovealliance.ui.ComposableContent
import org.grovealliance.ui.StringResource
import org.grovealliance.ui.theme.GroveTheme
import org.grovealliance.ui.theme.Spacings
import org.grovealliance.ui.theme.ThemePreviews

/**
 * [document] in a scrolling list filling the available space, below an article's [header] when
 * there is one.
 */
data class MarkdownDocumentLayout(
    val document: MarkdownDocument,
    val header: ArticleHeader?,
) : ComposableContent {

    @Composable
    override fun Content(modifier: Modifier) {
        LazyColumn(
            modifier = modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(Spacings.medium),
            contentPadding = PaddingValues(bottom = Spacings.medium),
        ) {
            if (header != null) {
                item(key = "article-header") {
                    Column {
                        header.Content()
                        HorizontalDivider()
                    }
                }
            }
            items(document.blocks) { block ->
                MarkdownBlockView(
                    block = block,
                    modifier = Modifier.padding(horizontal = Spacings.medium),
                )
            }
        }
    }
}

private class MarkdownDocumentLayoutPreviewProvider : PreviewParameterProvider<MarkdownDocumentLayout> {
    private val base = MarkdownDocumentLayout(
        document = MarkdownDocument.process(
            text = """
            ## Your Data
            We collect the data you choose to share with the study.

            - Health data you allow the app to read.
            - Your answers to surveys.
            """.trimIndent(),
        ),
        header = null,
    )
    override val values = sequenceOf(
        base,
        base.copy(
            header = ArticleHeader(
                title = StringResource(text = "Welcome to My Heart Counts"),
                date = StringResource(text = "Jan 1, 2026"),
                tags = listOf(StringResource(text = "Study")),
                image = null,
            ),
        ),
    )
}

@ThemePreviews
@Composable
private fun Preview(@PreviewParameter(MarkdownDocumentLayoutPreviewProvider::class) content: MarkdownDocumentLayout) {
    GroveTheme { content.Content() }
}
