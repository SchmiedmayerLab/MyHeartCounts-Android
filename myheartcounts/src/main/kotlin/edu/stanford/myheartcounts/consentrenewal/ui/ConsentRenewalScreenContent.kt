//
// This source file is part of the My Heart Counts Android open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package edu.stanford.myheartcounts.consentrenewal.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Draw
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import edu.stanford.myheartcounts.consentrenewal.ConsentRenewalScreenState
import edu.stanford.myheartcounts.consentrenewal.ConsentRenewalStep
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import org.grovealliance.onboarding.OnboardingActions
import org.grovealliance.onboarding.OnboardingInformation
import org.grovealliance.onboarding.OnboardingLayout
import org.grovealliance.onboarding.OnboardingTitle
import org.grovealliance.ui.AsyncTextButton
import org.grovealliance.ui.ComposableContent
import org.grovealliance.ui.GroveAppBar
import org.grovealliance.ui.GroveScaffold
import org.grovealliance.ui.GroveScaffoldState
import org.grovealliance.ui.ImageResource
import org.grovealliance.ui.StringResource
import org.grovealliance.ui.theme.GroveTheme
import org.grovealliance.ui.theme.ThemePreviews

/**
 * The consent renewal flow: the page of its current [state] beneath its app bar. Going back calls
 * [onBack] in every state, so the flow is never left by going back.
 */
data class ConsentRenewalScreenContent(
    val scaffoldState: GroveScaffoldState,
    val state: StateFlow<ConsentRenewalScreenState>,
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

private class ConsentRenewalScreenContentPreviewProvider : PreviewParameterProvider<ConsentRenewalScreenContent> {
    private val base = ConsentRenewalScreenContent(
        scaffoldState = GroveScaffoldState(appBar = GroveAppBar.Empty),
        state = MutableStateFlow(ConsentRenewalScreenState.Loading),
        onBack = {},
    )
    override val values = sequenceOf(
        base,
        base.copy(
            state = MutableStateFlow(
                ConsentRenewalScreenState.Content(
                    step = ConsentRenewalStep.Explainer,
                    layout = OnboardingLayout(
                        header = OnboardingTitle(
                            icon = ImageResource(image = Icons.Outlined.Draw),
                            title = StringResource("Consent Renewal"),
                            subtitle = StringResource(
                                "Our Study Consent document has been updated since you last signed it on Jan 1, 2026, 9:41 AM." +
                                    "\n\nPlease review the new Consent document and sign it again.",
                            ),
                        ),
                        content = OnboardingInformation(areas = emptyList()),
                        footer = OnboardingActions(
                            primaryButton = AsyncTextButton(
                                title = StringResource("Continue"),
                                action = {},
                            ),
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
    @PreviewParameter(ConsentRenewalScreenContentPreviewProvider::class) content: ConsentRenewalScreenContent,
) {
    GroveTheme { content.Content() }
}
