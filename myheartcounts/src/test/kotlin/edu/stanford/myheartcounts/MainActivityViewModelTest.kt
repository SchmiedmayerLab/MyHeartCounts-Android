//
// This source file is part of the My Heart Counts Android open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package edu.stanford.myheartcounts

import com.google.common.truth.Truth.assertThat
import edu.stanford.myheartcounts.consentrenewal.FakeConsentRenewalProvider
import edu.stanford.myheartcounts.firebase.FakeMHCFirebaseRegionInitializer
import edu.stanford.myheartcounts.firebase.MHCFirebaseError
import edu.stanford.myheartcounts.navigation.FakeNavigator
import edu.stanford.myheartcounts.navigation.MHCRoute
import edu.stanford.myheartcounts.navigation.NavigationEvent
import edu.stanford.myheartcounts.onboarding.OnboardingCompletionImpl
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.runTest
import org.grovealliance.account.AccountDetails
import org.grovealliance.account.FakeAccount
import org.grovealliance.storage.local.InMemoryKeyValueStorage
import org.grovealliance.testing.concurrency.MainDispatcherRule
import org.grovealliance.ui.StringResource
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class MainActivityViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()
    private val navigator = FakeNavigator()
    private val account = FakeAccount()
    private val onboardingCompletion = OnboardingCompletionImpl(storage = InMemoryKeyValueStorage())
    private val firebaseRegionInitializer = FakeMHCFirebaseRegionInitializer()
    private val consentRenewalProvider = FakeConsentRenewalProvider()

    @Test
    fun `launches into onboarding when onboarding was never completed`() {
        // when
        val initialRoot = (viewModel().state.value as MainActivityState.Content).initialRoot

        // then
        assertThat(initialRoot).isEqualTo(MHCRoute.Root.Onboarding)
    }

    @Test
    fun `launches into the study once onboarding was completed`() {
        // given
        onboardingCompletion.markComplete()

        // when
        val initialRoot = (viewModel().state.value as MainActivityState.Content).initialRoot

        // then
        assertThat(initialRoot).isEqualTo(MHCRoute.Root.Study)
    }

    @Test
    fun `launches into onboarding after a completed onboarding was reset`() {
        // given
        onboardingCompletion.markComplete()
        onboardingCompletion.reset()

        // when
        val initialRoot = (viewModel().state.value as MainActivityState.Content).initialRoot

        // then
        assertThat(initialRoot).isEqualTo(MHCRoute.Root.Onboarding)
    }

    @Test
    fun `shows the app when Firebase is configured`() {
        // when
        val state = viewModel().state.value

        // then
        assertThat(state).isInstanceOf(MainActivityState.Content::class.java)
    }

    @Test
    fun `names the region when the build has no Firebase configuration for it`() {
        // given
        firebaseRegionInitializer.setLaunchResult(result = Result.failure(MHCFirebaseError.NoConfiguration(region = "GB")))

        // when
        val state = viewModel().state.value as MainActivityState.Error

        // then
        assertThat(state.layout.message).isEqualTo(StringResource(MHCStrings.launch_error_no_configuration_message, "GB"))
    }

    @Test
    fun `shows a general launch error when Firebase cannot be initialized`() {
        // given
        firebaseRegionInitializer.setLaunchResult(result = Result.failure(IllegalStateException("broken options")))

        // when
        val state = viewModel().state.value as MainActivityState.Error

        // then
        assertThat(state.layout.message).isEqualTo(StringResource(MHCStrings.launch_error_message))
    }

    @Test
    fun `shows the app once trying again succeeds`() = runTest {
        // given
        firebaseRegionInitializer.setLaunchResult(result = Result.failure(IllegalStateException("broken options")))
        val viewModel = viewModel()
        val error = viewModel.state.value as MainActivityState.Error
        firebaseRegionInitializer.setLaunchResult(result = Result.success(Unit))

        // when
        error.layout.primaryButton.action()

        // then
        assertThat(viewModel.state.value).isEqualTo(MainActivityState.Content(initialRoot = MHCRoute.Root.Onboarding))
    }

    @Test
    fun `switches to onboarding when the account signs out`() {
        // given
        onboardingCompletion.markComplete()
        account.supplyUserDetails(details = AccountDetails())
        viewModel()

        // when
        account.removeUserDetails()

        // then
        assertThat(navigator.pushedEvents).containsExactly(NavigationEvent.SwitchRoot(root = MHCRoute.Root.Onboarding))
    }

    @Test
    fun `shows no consent renewal while none is pending`() {
        // when
        val renewal = viewModel().consentRenewal.value

        // then
        assertThat(renewal).isNull()
    }

    @Test
    fun `shows the pending consent renewal`() {
        // given
        val viewModel = viewModel()

        // when
        consentRenewalProvider.setPendingRenewal(version = "0.2.0")

        // then
        assertThat(viewModel.consentRenewal.value).isEqualTo(MHCRoute.ConsentRenewal(version = "0.2.0"))
    }

    @Test
    fun `stops showing the consent renewal once it is no longer pending`() {
        // given
        consentRenewalProvider.setPendingRenewal(version = "0.2.0")
        val viewModel = viewModel()

        // when
        consentRenewalProvider.setPendingRenewal(version = null)

        // then
        assertThat(viewModel.consentRenewal.value).isNull()
    }

    private fun viewModel() = MainActivityViewModel(
        navigator = navigator,
        account = account,
        onboardingCompletion = onboardingCompletion,
        firebaseRegionInitializer = firebaseRegionInitializer,
        consentRenewalProvider = consentRenewalProvider,
    )
}
