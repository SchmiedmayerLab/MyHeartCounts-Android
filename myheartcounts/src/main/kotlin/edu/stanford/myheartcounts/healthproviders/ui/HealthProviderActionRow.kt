//
// This source file is part of the My Heart Counts Android open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package edu.stanford.myheartcounts.healthproviders.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import org.grovealliance.ui.ComposableContent
import org.grovealliance.ui.StringResource
import org.grovealliance.ui.theme.Colors
import org.grovealliance.ui.theme.GroveTheme
import org.grovealliance.ui.theme.Spacings
import org.grovealliance.ui.theme.TextStyles
import org.grovealliance.ui.theme.ThemePreviews

/**
 * A row offering what can be done with a provider, titled [title] and calling [onClick] while
 * [isEnabled]; drawn in the error color when [isDestructive].
 */
data class HealthProviderActionRow(
    val title: StringResource,
    val isDestructive: Boolean,
    val isEnabled: Boolean,
    val onClick: () -> Unit,
) : ComposableContent {

    @Composable
    override fun Content(modifier: Modifier) {
        val color = when {
            !isEnabled -> Colors.onSurfaceVariant.copy(alpha = DISABLED_ALPHA)
            isDestructive -> Colors.error
            else -> Colors.primary
        }
        Text(
            modifier = modifier
                .fillMaxWidth()
                .clickable(enabled = isEnabled, role = Role.Button, onClick = onClick)
                .padding(Spacings.medium),
            text = title.text(),
            style = TextStyles.bodyLarge,
            color = color,
        )
    }

    private companion object {
        const val DISABLED_ALPHA = 0.5f
    }
}

@ThemePreviews
@Composable
private fun Preview() {
    GroveTheme {
        Column {
            HealthProviderActionRow(
                title = StringResource("Sync Now"),
                isDestructive = false,
                isEnabled = false,
                onClick = {},
            ).Content(modifier = Modifier)
            HealthProviderActionRow(
                title = StringResource("Disconnect"),
                isDestructive = true,
                isEnabled = true,
                onClick = {},
            ).Content(modifier = Modifier)
        }
    }
}
