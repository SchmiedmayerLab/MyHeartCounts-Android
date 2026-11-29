//
// This source file is part of the My Heart Counts Android open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package edu.stanford.myheartcounts.privacy

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import edu.stanford.myheartcounts.MHCStrings
import edu.stanford.myheartcounts.navigation.MHCRoute
import edu.stanford.myheartcounts.navigation.NavigationEvent
import edu.stanford.myheartcounts.navigation.Navigator
import edu.stanford.myheartcounts.privacy.ui.PrivacyPolicyScreenContent
import edu.stanford.myheartcounts.ui.MarkdownDocumentLayout
import edu.stanford.myheartcounts.ui.WebPageLayout
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import org.grovealliance.core.logging.groveLogger
import org.grovealliance.ui.AsyncTextButton
import org.grovealliance.ui.GroveErrorLayout
import org.grovealliance.ui.StringResource
import org.grovealliance.ui.groveAppBar
import org.grovealliance.ui.mutableScaffoldState

/**
 * Backs the privacy policy screen: loads the privacy policy of the participant's study variant,
 * offers to try again when it can't be shown, and closes the screen on request.
 */
class PrivacyPolicyViewModel(
    private val source: PrivacyPolicySource,
    private val navigator: Navigator,
) : ViewModel() {

    private val logger by groveLogger()
    private val scaffoldState = mutableScaffoldState(
        appBar = groveAppBar {
            title(resId = MHCStrings.privacy_policy_title)
            close(onClick = ::close)
        },
    )
    private val state = MutableStateFlow<PrivacyPolicyScreenState>(PrivacyPolicyScreenState.Loading)

    /**
     * The screen's content.
     */
    val screen = PrivacyPolicyScreenContent(
        scaffoldState = scaffoldState.asScaffoldState(),
        state = state.asStateFlow(),
    )

    init {
        load()
    }

    private fun load() {
        state.value = PrivacyPolicyScreenState.Loading
        viewModelScope.launch {
            state.value = source.privacyPolicy().fold(
                onSuccess = { policy -> PrivacyPolicyScreenState.Content(layout = layout(policy = policy)) },
                onFailure = {
                    logger.e(it) { "Failed to load the privacy policy." }
                    PrivacyPolicyScreenState.Error(layout = errorLayout())
                },
            )
        }
    }

    private fun layout(policy: PrivacyPolicy) = when (policy) {
        is PrivacyPolicy.Notice -> MarkdownDocumentLayout(
            document = policy.document,
            header = null,
        )
        is PrivacyPolicy.Website -> WebPageLayout(url = policy.url)
    }

    private fun close() {
        navigator.push(event = NavigationEvent.Close(route = MHCRoute.PrivacyPolicy))
    }

    private fun errorLayout() = GroveErrorLayout(
        title = StringResource(MHCStrings.privacy_policy_error_title),
        message = StringResource(MHCStrings.privacy_policy_error_message),
        primaryButton = AsyncTextButton(
            title = StringResource(MHCStrings.privacy_policy_retry),
            action = ::load,
        ),
    )
}
