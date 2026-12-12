//
// This source file is part of the My Heart Counts Android open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
// SPDX-License-Identifier: MIT
//

package edu.stanford.myheartcounts.dashboard.entry

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import org.grovealliance.ui.ComposableContent
import org.grovealliance.ui.StringResource
import org.grovealliance.ui.ValueBadge
import org.grovealliance.ui.theme.GroveTheme
import org.grovealliance.ui.theme.Sizes
import org.grovealliance.ui.theme.Spacings
import org.grovealliance.ui.theme.ThemePreviews

/**
 * A date row whose [date] and [time] read as tappable badges.
 *
 * @param label the row label
 */
@Immutable
data class EntryDateRow(
    val label: StringResource,
    val date: StateFlow<ValueBadge>,
    val time: StateFlow<ValueBadge>,
) : ComposableContent {
    @Composable
    override fun Content(modifier: Modifier) {
        val date by date.collectAsStateWithLifecycle()
        val time by time.collectAsStateWithLifecycle()

        Row(
            modifier = modifier.heightIn(min = Sizes.Content.large),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacings.small),
        ) {
            EntryRowLabel(text = label.text())
            date.Content()
            time.Content()
        }
    }
}

private class EntryDateRowPreviewProvider : PreviewParameterProvider<EntryDateRow> {
    private val base = EntryDateRow(
        label = StringResource("Date"),
        date = MutableStateFlow(
            ValueBadge(
                text = StringResource("Jan 1, 2026"),
                onClick = {},
            ),
        ),
        time = MutableStateFlow(
            ValueBadge(
                text = StringResource("01:02"),
                onClick = {},
            ),
        ),
    )
    override val values = sequenceOf(base)
}

@ThemePreviews
@Composable
private fun Preview(@PreviewParameter(EntryDateRowPreviewProvider::class) content: EntryDateRow) {
    GroveTheme { content.Content() }
}
