//
// This source file is part of the My Heart Counts Android open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package edu.stanford.myheartcounts.dashboard.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AddCircleOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import org.grovealliance.ui.ComposableContent
import org.grovealliance.ui.StringResource
import org.grovealliance.ui.theme.Colors
import org.grovealliance.ui.theme.GroveTheme
import org.grovealliance.ui.theme.Spacings
import org.grovealliance.ui.theme.TextStyles
import org.grovealliance.ui.theme.ThemePreviews

/**
 * A row naming something the participant can add data for, with a [hint] at what that takes.
 *
 * @param title what the data is for
 * @param hint what adding the data takes
 * @param addDataLabel what the add icon is announced as
 * @param onClick invoked to add the data, which an add icon at the end hints at; the row is not
 * tappable and shows no icon when omitted
 */
@Immutable
data class DataEntryRow(
    val title: StringResource,
    val hint: StringResource,
    val addDataLabel: StringResource,
    val onClick: (() -> Unit)?,
) : ComposableContent {

    @Composable
    override fun Content(modifier: Modifier) {
        val clickModifier = onClick?.let { Modifier.clickable(onClick = it) } ?: Modifier
        Row(
            modifier = modifier
                .fillMaxWidth()
                .then(clickModifier)
                .padding(Spacings.medium),
            horizontalArrangement = Arrangement.spacedBy(Spacings.small),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title.text(),
                    style = TextStyles.bodyLarge,
                    color = Colors.onSurface,
                )
                Text(
                    text = hint.text(),
                    style = TextStyles.bodyMedium,
                    color = Colors.onSurfaceVariant,
                )
            }
            if (onClick != null) {
                Icon(
                    imageVector = Icons.Outlined.AddCircleOutline,
                    contentDescription = addDataLabel.text(),
                    tint = Colors.primary,
                )
            }
        }
    }
}

private class DataEntryRowPreviewProvider : PreviewParameterProvider<DataEntryRow> {

    private val base = DataEntryRow(
        title = StringResource("Nicotine Exposure"),
        hint = StringResource("One question"),
        addDataLabel = StringResource("Add Data"),
        onClick = {},
    )

    override val values: Sequence<DataEntryRow> = sequenceOf(
        base,
        base.copy(
            title = StringResource("Sleep"),
            hint = StringResource("Collected automatically"),
            onClick = null,
        ),
    )
}

@ThemePreviews
@Composable
private fun Preview(
    @PreviewParameter(DataEntryRowPreviewProvider::class) content: DataEntryRow,
) {
    GroveTheme {
        content.Content(modifier = Modifier)
    }
}
