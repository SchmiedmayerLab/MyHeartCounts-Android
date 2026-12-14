//
// This source file is part of the My Heart Counts Android open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package edu.stanford.myheartcounts.healthproviders.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import edu.stanford.myheartcounts.healthproviders.HealthProvidersViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import org.grovealliance.core.viewmodel.groveViewModel
import org.grovealliance.ui.ComposableContent
import org.grovealliance.ui.GroveScaffold
import org.grovealliance.ui.GroveScaffoldState
import org.grovealliance.ui.GroveSectionList
import org.grovealliance.ui.StringResource
import org.grovealliance.ui.groveAppBar
import org.grovealliance.ui.groveSectionList
import org.grovealliance.ui.theme.GroveTheme
import org.grovealliance.ui.theme.ThemePreviews

/**
 * The wearable providers the participant can connect, each with its connection.
 */
@Composable
fun HealthProvidersScreen() {
    groveViewModel<HealthProvidersViewModel>().screen.Content()
}

/**
 * The providers in their [sections] beneath the app bar, following their changes.
 */
data class HealthProvidersScreenContent(
    val scaffoldState: GroveScaffoldState,
    val sections: StateFlow<GroveSectionList>,
) : ComposableContent {

    @Composable
    override fun Content(modifier: Modifier) {
        val sections by sections.collectAsStateWithLifecycle()
        GroveScaffold(state = scaffoldState) {
            sections.Content(modifier = modifier)
        }
    }
}

private class HealthProvidersScreenContentPreviewProvider : PreviewParameterProvider<HealthProvidersScreenContent> {
    override val values = sequenceOf(
        HealthProvidersScreenContent(
            scaffoldState = GroveScaffoldState(
                appBar = groveAppBar {
                    close {}
                    title(StringResource("Connected Devices & Services"))
                },
            ),
            sections = MutableStateFlow(groveSectionList {}),
        ),
    )
}

@ThemePreviews
@Composable
private fun Preview(
    @PreviewParameter(HealthProvidersScreenContentPreviewProvider::class) content: HealthProvidersScreenContent,
) {
    GroveTheme { content.Content() }
}
