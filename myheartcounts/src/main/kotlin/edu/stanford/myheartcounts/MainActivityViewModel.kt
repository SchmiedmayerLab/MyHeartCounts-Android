//
// This source file is part of the My Heart Counts Android open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package edu.stanford.myheartcounts

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import edu.stanford.myheartcounts.consentrenewal.ConsentRenewalProvider
import edu.stanford.myheartcounts.firebase.MHCFirebaseError
import edu.stanford.myheartcounts.firebase.MHCFirebaseRegionInitializer
import edu.stanford.myheartcounts.navigation.MHCRoute
import edu.stanford.myheartcounts.navigation.NavigationEvent
import edu.stanford.myheartcounts.navigation.Navigator
import edu.stanford.myheartcounts.onboarding.OnboardingCompletion
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import org.grovealliance.account.Account
import org.grovealliance.account.observeSignOutEvents
import org.grovealliance.core.logging.groveLogger
import org.grovealliance.ui.AsyncTextButton
import org.grovealliance.ui.GroveErrorLayout
import org.grovealliance.ui.StringResource

/**
 * Drives the app's top-level route: the study once onboarding has been completed, onboarding
 * otherwise, and back to onboarding whenever the account signs out. A pending consent renewal is
 * shown over the study.
 */
class MainActivityViewModel(
    private val navigator: Navigator,
    private val account: Account,
    onboardingCompletion: OnboardingCompletion,
    private val firebaseRegionInitializer: MHCFirebaseRegionInitializer,
    consentRenewalProvider: ConsentRenewalProvider,
) : ViewModel() {

    private val logger by groveLogger()
    private val initialRoot = if (onboardingCompletion.isComplete) MHCRoute.Root.Study else MHCRoute.Root.Onboarding
    private val _state = MutableStateFlow(launchState())
    val state = _state.asStateFlow()

    /**
     * The consent renewal to show over the study, or null while none is pending.
     */
    val consentRenewal: StateFlow<MHCRoute.ConsentRenewal?> = consentRenewalProvider.pendingRenewal
        .map { version -> version?.let { MHCRoute.ConsentRenewal(version = it) } }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = consentRenewalProvider.currentPendingRenewal?.let { MHCRoute.ConsentRenewal(version = it) },
        )

    init {
        viewModelScope.launch {
            account.observeSignOutEvents().collect {
                navigator.push(NavigationEvent.SwitchRoot(MHCRoute.Root.Onboarding))
            }
        }
    }

    private fun launchState(): MainActivityState = firebaseRegionInitializer.initializeForLaunch().fold(
        onSuccess = { MainActivityState.Content(initialRoot = initialRoot) },
        onFailure = { failure ->
            logger.e(failure) { "Firebase could not be configured at launch." }
            MainActivityState.Error(layout = launchErrorLayout(failure = failure))
        },
    )

    private fun retry() {
        _state.value = launchState()
    }

    private fun launchErrorLayout(failure: Throwable) = GroveErrorLayout(
        title = StringResource(MHCStrings.launch_error_title),
        message = if (failure is MHCFirebaseError.NoConfiguration) {
            StringResource(MHCStrings.launch_error_no_configuration_message, failure.region)
        } else {
            StringResource(MHCStrings.launch_error_message)
        },
        primaryButton = AsyncTextButton(
            title = StringResource(MHCStrings.launch_error_retry),
            action = ::retry,
        ),
    )
}

/**
 * What the app shows at its root.
 */
sealed interface MainActivityState {

    /**
     * Firebase could not be configured at launch; [layout] explains why and offers to try again.
     */
    data class Error(val layout: GroveErrorLayout) : MainActivityState

    /**
     * The app, with its back stack initialised with [initialRoot].
     */
    data class Content(val initialRoot: MHCRoute.Root) : MainActivityState
}
