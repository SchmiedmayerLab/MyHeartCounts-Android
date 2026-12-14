//
// This source file is part of the My Heart Counts Android open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package edu.stanford.myheartcounts.healthproviders.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Sensors
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import edu.stanford.myheartcounts.ui.MHCColors
import org.grovealliance.ui.ComposableContent
import org.grovealliance.ui.StringResource
import org.grovealliance.ui.theme.Colors
import org.grovealliance.ui.theme.GroveTheme
import org.grovealliance.ui.theme.Sizes
import org.grovealliance.ui.theme.Spacings
import org.grovealliance.ui.theme.TextStyles
import org.grovealliance.ui.theme.ThemePreviews
import org.grovealliance.ui.theme.resolve

/**
 * A provider's [name] beside its [status], with [notes] beneath it. A spinner shows while the
 * provider [isInProgress], and otherwise a warning while [isWarning].
 */
data class HealthProviderStatusRow(
    val name: String,
    val status: StringResource,
    val notes: List<StringResource>,
    val isWarning: Boolean,
    val isInProgress: Boolean,
) : ComposableContent {

    @Composable
    override fun Content(modifier: Modifier) {
        val statusText = status.text()
        val noteTexts = notes.map { it.text() }
        Row(
            modifier = modifier
                .fillMaxWidth()
                .padding(Spacings.medium)
                .clearAndSetSemantics {
                    contentDescription = (listOf(name, statusText) + noteTexts).joinToString(separator = ". ")
                },
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacings.medium),
        ) {
            Icon(
                modifier = Modifier.size(LOGO_SIZE),
                imageVector = Icons.Default.Sensors,
                contentDescription = null,
                tint = Colors.primary,
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(Spacings.extraSmall),
            ) {
                Text(text = name, style = TextStyles.titleMedium, fontWeight = FontWeight.SemiBold)
                Text(
                    text = statusText,
                    style = TextStyles.bodyMedium,
                    color = if (isWarning) MHCColors.orange.resolve() else Colors.onSurfaceVariant,
                )
                noteTexts.forEach { note ->
                    Text(text = note, style = TextStyles.bodySmall, color = Colors.onSurfaceVariant)
                }
            }
            when {
                isInProgress -> CircularProgressIndicator(modifier = Modifier.size(Sizes.Icon.small))
                isWarning -> Icon(
                    imageVector = Icons.Default.Warning,
                    contentDescription = null,
                    tint = MHCColors.orange.resolve(),
                )
            }
        }
    }

    private companion object {
        val LOGO_SIZE = 32.dp
    }
}

@ThemePreviews
@Composable
private fun Preview() {
    GroveTheme {
        Column {
            HealthProviderStatusRow(
                name = "Oura",
                status = StringResource("Last synced 5 minutes ago"),
                notes = listOf(StringResource("Synced recently")),
                isWarning = false,
                isInProgress = false,
            ).Content(modifier = Modifier)
            HealthProviderStatusRow(
                name = "Withings",
                status = StringResource("Access to Withings expired or was revoked."),
                notes = emptyList(),
                isWarning = true,
                isInProgress = false,
            ).Content(modifier = Modifier)
        }
    }
}
