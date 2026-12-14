//
// This source file is part of the My Heart Counts Android open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package edu.stanford.myheartcounts.healthproviders

import androidx.lifecycle.viewModelScope
import com.google.common.truth.Truth.assertThat
import edu.stanford.myheartcounts.MHCStrings
import edu.stanford.myheartcounts.healthproviders.HealthProviderConnection.Status
import edu.stanford.myheartcounts.navigation.FakeNavigator
import edu.stanford.myheartcounts.navigation.MHCRoute
import edu.stanford.myheartcounts.navigation.NavigationEvent
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancel
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.grovealliance.core.foundation.FakeTimeProvider
import org.grovealliance.testing.concurrency.MainDispatcherRule
import org.grovealliance.ui.StringResource
import org.junit.Rule
import org.junit.Test
import java.time.Instant

@OptIn(ExperimentalCoroutinesApi::class)
class HealthProvidersViewModelTest {

    private val dispatcher = StandardTestDispatcher()

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule(testDispatcher = dispatcher)
    private val navigator = FakeNavigator()
    private val manager = FakeHealthProviderManager(state = HealthProviderManagerState(connections = emptyList()))
    private val mapper = RecordingHealthProvidersMapper()
    private val viewModel by lazy {
        HealthProvidersViewModel(
            navigator = navigator,
            manager = manager,
            mapper = mapper,
            timeProvider = FakeTimeProvider(),
        )
    }

    /**
     * Runs [body], then stops the view model's clock that refreshes the relative times, which would
     * otherwise keep the test scheduler busy forever.
     */
    private fun test(body: suspend TestScope.() -> Unit) = runTest(dispatcher) {
        try {
            body()
        } finally {
            viewModel.viewModelScope.cancel()
        }
    }

    @Test
    fun `explains a first connection before connecting`() = test {
        // when
        select(provider = HealthProvider.Oura, operation = HealthProviderOperation.Connect)

        // then
        assertThat(widgets().bottomSheet).isNotNull()
        assertThat(mapper.explainer).isNotNull()
        assertThat(manager.connected).isEmpty()
    }

    @Test
    fun `connects once the participant continued from the explanation`() = test {
        // given
        manager.connectResult = Result.success(HealthProviderConnectOutcome.Connected(provider = HealthProvider.Oura))
        select(provider = HealthProvider.Oura, operation = HealthProviderOperation.Connect)

        // when
        requireNotNull(mapper.explainerActionSink).push(HealthProvidersAction.ExplainerContinued(provider = HealthProvider.Oura))
        runCurrent()

        // then
        assertThat(manager.connected).containsExactly(HealthProvider.Oura)
        assertThat(mapper.dialogs.single().title)
            .isEqualTo(StringResource(MHCStrings.health_provider_connected_title, "Oura"))
    }

    @Test
    fun `closes itself`() = test {
        // given
        select(provider = HealthProvider.Oura, operation = HealthProviderOperation.Connect)

        // when
        requireNotNull(mapper.explainerActionSink).push(HealthProvidersAction.Close)

        // then
        assertThat(navigator.pushedEvents).containsExactly(NavigationEvent.Close(route = MHCRoute.HealthProviders))
    }

    @Test
    fun `connects again without explaining once a provider was connected before`() = test {
        // given
        manager.state.value = HealthProviderManagerState(
            connections = listOf(HealthProviderConnection(provider = HealthProvider.Withings, status = Status.Disconnected)),
        )

        // when
        select(provider = HealthProvider.Withings, operation = HealthProviderOperation.Connect)

        // then
        assertThat(manager.connected).containsExactly(HealthProvider.Withings)
        assertThat(widgets().dialog).isNull()
    }

    @Test
    fun `shows why connecting failed`() = test {
        // given
        manager.state.value = HealthProviderManagerState(
            connections = listOf(HealthProviderConnection(provider = HealthProvider.Withings, status = Status.Error)),
        )
        manager.connectResult = Result.failure(HealthProviderError.Unreachable(provider = HealthProvider.Withings))

        // when
        select(provider = HealthProvider.Withings, operation = HealthProviderOperation.Reconnect)

        // then
        assertThat(widgets().toast?.message)
            .isEqualTo(StringResource(MHCStrings.health_provider_error_unreachable, "Withings"))
    }

    @Test
    fun `asks before reconnecting a connected provider`() = test {
        // given
        manager.state.value = HealthProviderManagerState(
            connections = listOf(
                synced(provider = HealthProvider.GoogleHealth)
                    .copy(scopes = listOf("https://www.googleapis.com/auth/googlehealth.sleep.readonly")),
            ),
        )

        // when
        select(provider = HealthProvider.GoogleHealth, operation = HealthProviderOperation.Reconnect)
        val dialog = mapper.dialogs.single()
        dialog.confirmButton.action()
        runCurrent()

        // then
        assertThat(manager.connected).containsExactly(HealthProvider.GoogleHealth)
    }

    @Test
    fun `disconnects once confirmed`() = test {
        // given
        manager.state.value = HealthProviderManagerState(connections = listOf(synced(provider = HealthProvider.Oura)))
        select(provider = HealthProvider.Oura, operation = HealthProviderOperation.Disconnect)
        val dialog = mapper.dialogs.single()

        // when
        dialog.confirmButton.action()
        runCurrent()

        // then
        assertThat(manager.disconnected).containsExactly(HealthProvider.Oura)
        assertThat(widgets().toast?.message).isEqualTo(StringResource(MHCStrings.health_provider_disconnected, "Oura"))
    }

    @Test
    fun `syncs a provider`() = test {
        // given
        manager.state.value = HealthProviderManagerState(connections = listOf(synced(provider = HealthProvider.Oura)))

        // when
        select(provider = HealthProvider.Oura, operation = HealthProviderOperation.Sync)

        // then
        assertThat(manager.synced).containsExactly(HealthProvider.Oura)
    }

    private fun TestScope.select(provider: HealthProvider, operation: HealthProviderOperation) {
        runCurrent()
        viewModel.screen.sections.value.provider(provider = provider).actionRows()
            .single { it.title == StringResource(operation.title) }
            .onClick()
        runCurrent()
    }

    private fun synced(provider: HealthProvider) = HealthProviderConnection(
        provider = provider,
        status = Status.Connected,
        initialSyncCompletedAt = Instant.EPOCH,
    )

    private fun widgets() = viewModel.screen.scaffoldState.widgets.value
}
