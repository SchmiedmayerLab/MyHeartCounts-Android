//
// This source file is part of the My Heart Counts Android open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package edu.stanford.myheartcounts.healthproviders

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import edu.stanford.myheartcounts.healthproviders.ui.HealthProvidersScreenContent
import edu.stanford.myheartcounts.navigation.MHCRoute
import edu.stanford.myheartcounts.navigation.NavigationEvent
import edu.stanford.myheartcounts.navigation.Navigator
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import org.grovealliance.core.foundation.TimeProvider
import org.grovealliance.core.logging.groveLogger
import org.grovealliance.ui.ActionSource
import org.grovealliance.ui.mutableScaffoldState
import org.grovealliance.ui.showErrorToast
import kotlin.time.Duration.Companion.seconds

/**
 * Backs the wearable providers screen: lists the providers with their connections, and connects,
 * syncs and disconnects them through the [manager], explaining a first connection and confirming
 * reconnecting and disconnecting.
 */
class HealthProvidersViewModel(
    private val navigator: Navigator,
    private val manager: HealthProviderManager,
    private val mapper: HealthProvidersMapper,
    timeProvider: TimeProvider,
) : ViewModel() {

    private val logger by groveLogger()
    private val actionSink = ActionSource(::onAction).sink<HealthProvidersAction>()
    private val scaffoldState = mutableScaffoldState(appBar = mapper.mapAppBar(actionSink = actionSink))
    private val isProcessing = MutableStateFlow(false)

    /**
     * Ticks every so often so that relative times and the sync throttling stay up to date. Each
     * mapping reads the clock itself, so a change between two ticks isn't shown with a stale time.
     */
    private val ticks = flow {
        while (true) {
            emit(Unit)
            delay(REFRESH_INTERVAL)
        }
    }

    /**
     * The screen's content.
     */
    val screen = HealthProvidersScreenContent(
        scaffoldState = scaffoldState.asScaffoldState(),
        sections = combine(manager.state, isProcessing, ticks) { state, isProcessing, _ ->
            mapper.mapSections(
                input = HealthProvidersInput(
                    state = state,
                    isProcessing = isProcessing,
                    now = timeProvider.nowInstant(),
                    actionSink = actionSink,
                ),
            )
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = mapper.mapSections(
                input = HealthProvidersInput(
                    state = manager.state.value,
                    isProcessing = false,
                    now = timeProvider.nowInstant(),
                    actionSink = actionSink,
                ),
            ),
        ),
    )

    private fun onAction(action: HealthProvidersAction) {
        when (action) {
            HealthProvidersAction.Close -> navigator.push(event = NavigationEvent.Close(route = MHCRoute.HealthProviders))
            is HealthProvidersAction.OperationSelected -> perform(provider = action.provider, operation = action.operation)
            is HealthProvidersAction.ExplainerContinued -> {
                scaffoldState.dismissBottomSheet()
                connect(provider = action.provider)
            }
            HealthProvidersAction.ExplainerClosed -> scaffoldState.dismissBottomSheet()
            is HealthProvidersAction.ReconnectConfirmed -> connect(provider = action.provider)
            is HealthProvidersAction.DisconnectConfirmed -> disconnect(provider = action.provider)
            HealthProvidersAction.PrivacyPolicySelected ->
                navigator.push(event = NavigationEvent.NavigateTo(route = MHCRoute.PrivacyPolicy))
        }
    }

    private fun perform(provider: HealthProvider, operation: HealthProviderOperation) {
        val connection = manager.state.value.connection(provider = provider)
        when (operation) {
            // A first connection explains what is shared before the authorization starts.
            HealthProviderOperation.Connect -> if (connection == null) {
                scaffoldState.showBottomSheet(sheet = mapper.mapExplainer(provider = provider, actionSink = actionSink))
            } else {
                connect(provider = provider)
            }
            HealthProviderOperation.Reconnect -> if (connection?.isConnected == true) {
                scaffoldState.showDialog(dialog = mapper.mapReconnectDialog(provider = provider, actionSink = actionSink))
            } else {
                connect(provider = provider)
            }
            // A sync can take minutes; its progress shows in the provider's status, and the other
            // operations stay available meanwhile.
            HealthProviderOperation.Sync -> run(blocksOtherOperations = false) { manager.sync(provider = provider) }
            HealthProviderOperation.Disconnect ->
                scaffoldState.showDialog(dialog = mapper.mapDisconnectDialog(provider = provider, actionSink = actionSink))
        }
    }

    private fun connect(provider: HealthProvider) = run {
        val outcome = manager.connect(provider = provider)
        if (outcome is HealthProviderConnectOutcome.Connected && outcome.provider == provider) {
            scaffoldState.showDialog(dialog = mapper.mapConnectedDialog(provider = provider))
        }
    }

    private fun disconnect(provider: HealthProvider) = run {
        manager.disconnect(provider = provider)
        scaffoldState.showToast(message = mapper.mapDisconnected(provider = provider))
    }

    /**
     * Runs [operation], showing why it failed if it did; other operations are unavailable meanwhile
     * if it [blocksOtherOperations].
     */
    @Suppress("detekt:TooGenericExceptionCaught")
    private fun run(blocksOtherOperations: Boolean = true, operation: suspend () -> Unit) {
        if (blocksOtherOperations) isProcessing.value = true
        viewModelScope.launch {
            try {
                operation()
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (error: Exception) {
                logger.e(error) { "A health provider operation failed." }
                scaffoldState.showErrorToast(message = mapper.mapError(error = error))
            } finally {
                if (blocksOtherOperations) isProcessing.value = false
            }
        }
    }

    private companion object {
        val REFRESH_INTERVAL = 30.seconds
    }
}
