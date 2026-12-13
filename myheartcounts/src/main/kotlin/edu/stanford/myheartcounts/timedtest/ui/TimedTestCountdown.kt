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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import org.grovealliance.ui.ComposableContent
import org.grovealliance.ui.StringResource
import org.grovealliance.ui.theme.Colors
import org.grovealliance.ui.theme.GroveTheme
import org.grovealliance.ui.theme.Spacings
import org.grovealliance.ui.theme.TextStyles
import org.grovealliance.ui.theme.ThemePreviews
import org.grovealliance.ui.theme.bold

/**
 * The time [remaining] in a timed test, as it changes, with a [message] below.
 */
data class TimedTestCountdown(
    val remaining: StateFlow<StringResource>,
    val message: StringResource,
) : ComposableContent {

    @Composable
    override fun Content(modifier: Modifier) {
        val remaining by remaining.collectAsStateWithLifecycle()
        Column(
            modifier = modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(Spacings.medium),
        ) {
            Text(
                text = remaining.text(),
                style = TextStyles.displayLarge.bold().copy(fontFeatureSettings = MONOSPACED_DIGITS),
                color = Colors.onSurface,
            )
            Text(
                text = message.text(),
                style = TextStyles.bodyMedium,
                color = Colors.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
    }

    private companion object {
        const val MONOSPACED_DIGITS = "tnum"
    }
}

private class TimedTestCountdownPreviewProvider : PreviewParameterProvider<TimedTestCountdown> {
    private val base = TimedTestCountdown(
        remaining = MutableStateFlow(StringResource("5:42")),
        message = StringResource("Your test is in progress. Keep going until your phone vibrates."),
    )
    override val values = sequenceOf(
        base,
        base.copy(
            remaining = MutableStateFlow(StringResource("0:00")),
            message = StringResource("Done! Counting your last steps…"),
        ),
    )
}

@ThemePreviews
@Composable
private fun Preview(@PreviewParameter(TimedTestCountdownPreviewProvider::class) content: TimedTestCountdown) {
    GroveTheme { content.Content() }
}
