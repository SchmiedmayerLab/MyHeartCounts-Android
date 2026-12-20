//
// This source file is part of the My Heart Counts Android open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package edu.stanford.myheartcounts.ui

import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import org.grovealliance.ui.ComposableContent
import org.grovealliance.ui.StringResource
import org.grovealliance.ui.theme.GroveTheme
import org.grovealliance.ui.theme.Spacings
import org.grovealliance.ui.theme.ThemePreviews

/**
 * A [link] shown as a row of a card.
 */
data class ExternalLinkRow(val link: ExternalLink) : ComposableContent {

    @Composable
    override fun Content(modifier: Modifier) {
        link.Content(modifier = modifier.padding(Spacings.medium))
    }
}

@ThemePreviews
@Composable
private fun Preview() {
    GroveTheme {
        ExternalLinkRow(
            link = ExternalLink(
                text = StringResource("About the My Heart Counts Study"),
                onClicked = {},
            ),
        ).Content()
    }
}
