//
// This source file is part of the My Heart Counts Android open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package edu.stanford.myheartcounts.timedtest.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.DirectionsRun
import androidx.compose.material.icons.automirrored.filled.DirectionsWalk
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import org.grovealliance.ui.ComposableContent
import org.grovealliance.ui.ImageResource
import org.grovealliance.ui.StringResource
import org.grovealliance.ui.theme.Colors
import org.grovealliance.ui.theme.GroveTheme
import org.grovealliance.ui.theme.Sizes
import org.grovealliance.ui.theme.Spacings
import org.grovealliance.ui.theme.TextStyles
import org.grovealliance.ui.theme.ThemePreviews
import org.grovealliance.ui.theme.bold

/**
 * The [icon] and [title] of a timed test.
 */
data class TimedTestHeader(
    val icon: ImageResource,
    val title: StringResource,
) : ComposableContent {

    @Composable
    override fun Content(modifier: Modifier) {
        Column(
            modifier = modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(Spacings.medium),
        ) {
            icon.Content(modifier = Modifier.size(Sizes.Icon.large))
            Text(
                text = title.text(),
                style = TextStyles.headlineSmall.bold(),
                color = Colors.onSurface,
                textAlign = TextAlign.Center,
            )
        }
    }
}

private class TimedTestHeaderPreviewProvider : PreviewParameterProvider<TimedTestHeader> {
    private val base = TimedTestHeader(
        icon = ImageResource(image = Icons.AutoMirrored.Filled.DirectionsWalk),
        title = StringResource("6-Minute Walk Test"),
    )
    override val values = sequenceOf(
        base,
        base.copy(
            icon = ImageResource(image = Icons.AutoMirrored.Filled.DirectionsRun),
            title = StringResource("12-Minute Run Test"),
        ),
    )
}

@ThemePreviews
@Composable
private fun Preview(@PreviewParameter(TimedTestHeaderPreviewProvider::class) content: TimedTestHeader) {
    GroveTheme { content.Content() }
}
