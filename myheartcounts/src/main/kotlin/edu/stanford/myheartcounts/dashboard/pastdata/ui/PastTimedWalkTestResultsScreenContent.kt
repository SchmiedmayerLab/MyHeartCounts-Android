//
// This source file is part of the My Heart Counts Android open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package edu.stanford.myheartcounts.dashboard.pastdata.ui

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import edu.stanford.myheartcounts.dashboard.pastdata.PastTimedWalkTestResultsScreenState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import org.grovealliance.ui.AsyncTextButton
import org.grovealliance.ui.ComposableContent
import org.grovealliance.ui.GroveErrorLayout
import org.grovealliance.ui.GroveScaffold
import org.grovealliance.ui.GroveScaffoldState
import org.grovealliance.ui.StringResource
import org.grovealliance.ui.groveAppBar
import org.grovealliance.ui.theme.GroveTheme
import org.grovealliance.ui.theme.ThemePreviews

/**
 * The past timed test results screen: the layout of its current [state] beneath its app bar.
 */
data class PastTimedWalkTestResultsScreenContent(
    val scaffoldState: GroveScaffoldState,
    val state: StateFlow<PastTimedWalkTestResultsScreenState>,
) : ComposableContent {

    @Composable
    override fun Content(modifier: Modifier) {
        val state by state.collectAsStateWithLifecycle()
        GroveScaffold(state = scaffoldState) {
            state.layout.Content(modifier = modifier.fillMaxSize())
        }
    }
}

private class PastTimedWalkTestResultsScreenContentPreviewProvider :
    PreviewParameterProvider<PastTimedWalkTestResultsScreenContent> {
    private val base = PastTimedWalkTestResultsScreenContent(
        scaffoldState = GroveScaffoldState(
            appBar = groveAppBar {
                back {}
                title(StringResource("Past Timed Walk/Run Test Results"))
            },
        ),
        state = MutableStateFlow(PastTimedWalkTestResultsScreenState.Loading),
    )
    override val values = sequenceOf(
        base,
        base.copy(
            state = MutableStateFlow(
                PastTimedWalkTestResultsScreenState.Error(
                    layout = GroveErrorLayout(
                        title = StringResource("Results Unavailable"),
                        message = StringResource("Your past results couldn’t be loaded. Please check your connection and try again."),
                        primaryButton = AsyncTextButton(
                            title = StringResource("Try Again"),
                            action = {},
                        ),
                    ),
                ),
            ),
        ),
    )
}

@ThemePreviews
@Composable
private fun Preview(
    @PreviewParameter(PastTimedWalkTestResultsScreenContentPreviewProvider::class) content: PastTimedWalkTestResultsScreenContent,
) {
    GroveTheme { content.Content() }
}
