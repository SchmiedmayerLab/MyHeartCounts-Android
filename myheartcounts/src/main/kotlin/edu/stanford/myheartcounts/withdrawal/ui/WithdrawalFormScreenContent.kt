//
// This source file is part of the My Heart Counts Android open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package edu.stanford.myheartcounts.withdrawal.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import edu.stanford.myheartcounts.withdrawal.WithdrawalFormScreenState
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
 * The withdrawal form screen: the layout of its current [state] beneath its app bar. Going back
 * calls [onBack], which decides whether the screen may be left.
 */
data class WithdrawalFormScreenContent(
    val scaffoldState: GroveScaffoldState,
    val state: StateFlow<WithdrawalFormScreenState>,
    val onBack: () -> Unit,
) : ComposableContent {

    @Composable
    override fun Content(modifier: Modifier) {
        val state by state.collectAsStateWithLifecycle()
        BackHandler(onBack = onBack)
        GroveScaffold(state = scaffoldState) {
            state.layout.Content(modifier = modifier.fillMaxSize())
        }
    }
}

private class WithdrawalFormScreenContentPreviewProvider : PreviewParameterProvider<WithdrawalFormScreenContent> {
    private val base = WithdrawalFormScreenContent(
        scaffoldState = GroveScaffoldState(
            appBar = groveAppBar {
                title(StringResource("Withdraw from Study"))
                back {}
            },
        ),
        state = MutableStateFlow(WithdrawalFormScreenState.Loading),
        onBack = {},
    )
    override val values = sequenceOf(
        base,
        base.copy(
            state = MutableStateFlow(
                WithdrawalFormScreenState.Error(
                    layout = GroveErrorLayout(
                        title = StringResource("Withdrawal Form Unavailable"),
                        message = StringResource("The withdrawal form couldn't be loaded. Please try again."),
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
    @PreviewParameter(WithdrawalFormScreenContentPreviewProvider::class) content: WithdrawalFormScreenContent,
) {
    GroveTheme { content.Content() }
}
