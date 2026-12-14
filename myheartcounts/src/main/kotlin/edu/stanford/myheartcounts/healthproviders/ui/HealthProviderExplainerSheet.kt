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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Cloud
import androidx.compose.material.icons.outlined.HighlightOff
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.MonitorHeart
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import edu.stanford.myheartcounts.ui.ExternalLink
import org.grovealliance.ui.BottomSheetComposableContent
import org.grovealliance.ui.GroveAppBar
import org.grovealliance.ui.StaticGroveScaffold
import org.grovealliance.ui.StringResource
import org.grovealliance.ui.groveAppBar
import org.grovealliance.ui.theme.Colors
import org.grovealliance.ui.theme.GroveTheme
import org.grovealliance.ui.theme.Spacings
import org.grovealliance.ui.theme.TextStyles
import org.grovealliance.ui.theme.ThemePreviews

/**
 * Explains, before a provider is connected for the first time, what is shared and how: the
 * [sharedData] the study receives, where it comes from, how it relates to Health Connect and how
 * to disconnect, beneath [appBar], with a link to the privacy policy through
 * [onPrivacyPolicySelected].
 */
data class HealthProviderExplainerSheet(
    val appBar: GroveAppBar,
    val data: StringResource,
    val sharedData: StringResource,
    val source: StringResource,
    val duplicates: StringResource,
    val disconnect: StringResource,
    val privacyPolicy: StringResource,
    val onPrivacyPolicySelected: () -> Unit,
) : BottomSheetComposableContent {

    override val skipPartiallyExpanded: Boolean = true

    @Composable
    override fun Content(modifier: Modifier) {
        StaticGroveScaffold(appBar = appBar) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(Spacings.medium),
                verticalArrangement = Arrangement.spacedBy(Spacings.large),
            ) {
                Item(icon = Icons.Outlined.MonitorHeart, text = data, detail = sharedData)
                Item(icon = Icons.Outlined.Cloud, text = source)
                Item(icon = Icons.Outlined.Layers, text = duplicates)
                Item(icon = Icons.Outlined.HighlightOff, text = disconnect)
                ExternalLink(text = privacyPolicy, onClicked = onPrivacyPolicySelected).Content(modifier = Modifier)
            }
        }
    }

    @Composable
    private fun Item(
        icon: ImageVector,
        text: StringResource,
        detail: StringResource? = null,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(Spacings.medium),
        ) {
            Icon(imageVector = icon, contentDescription = null, tint = Colors.primary)
            Column(verticalArrangement = Arrangement.spacedBy(Spacings.extraSmall)) {
                Text(text = text.text(), style = TextStyles.bodyMedium)
                detail?.let {
                    Text(text = it.text(), style = TextStyles.bodySmall, color = Colors.onSurfaceVariant)
                }
            }
        }
    }
}

@ThemePreviews
@Composable
private fun Preview() {
    GroveTheme {
        HealthProviderExplainerSheet(
            appBar = groveAppBar {
                close {}
                title(StringResource("Connect Oura"))
            },
            data = StringResource("The My Heart Counts study will receive the following data from Oura:"),
            sharedData = StringResource("Sleep, readiness, daily activity and heart rate."),
            source = StringResource("The data comes from Oura's servers, not from your device."),
            duplicates = StringResource("You don't need to turn Health Connect off."),
            disconnect = StringResource("You can disconnect at any time from your account."),
            privacyPolicy = StringResource("Privacy Policy"),
            onPrivacyPolicySelected = {},
        ).Content(modifier = Modifier)
    }
}
