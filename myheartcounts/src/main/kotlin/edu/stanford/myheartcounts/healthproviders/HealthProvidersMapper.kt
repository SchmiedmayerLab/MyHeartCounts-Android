//
// This source file is part of the My Heart Counts Android open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package edu.stanford.myheartcounts.healthproviders

import androidx.annotation.StringRes
import edu.stanford.myheartcounts.MHCPlurals
import edu.stanford.myheartcounts.MHCStrings
import edu.stanford.myheartcounts.healthproviders.HealthProviderConnection.DisplayState
import edu.stanford.myheartcounts.healthproviders.ui.HealthProviderActionRow
import edu.stanford.myheartcounts.healthproviders.ui.HealthProviderExplainerSheet
import edu.stanford.myheartcounts.healthproviders.ui.HealthProviderStatusRow
import org.grovealliance.ui.ActionSink
import org.grovealliance.ui.AsyncTextButton
import org.grovealliance.ui.CardRow
import org.grovealliance.ui.GroveAlertDialog
import org.grovealliance.ui.GroveAppBar
import org.grovealliance.ui.GroveSectionBuilderScope
import org.grovealliance.ui.GroveSectionList
import org.grovealliance.ui.StringResource
import org.grovealliance.ui.groveAppBar
import org.grovealliance.ui.groveSectionList
import org.grovealliance.ui.theme.Colors
import java.time.Duration
import java.time.Instant

/**
 * Presents the wearable providers screen: the providers with their connections and what can be
 * done with each, and the sheets and dialogs it shows.
 */
interface HealthProvidersMapper {

    /**
     * The screen's app bar, closing it through [actionSink].
     */
    fun mapAppBar(actionSink: ActionSink<HealthProvidersAction>): GroveAppBar

    /**
     * The sections listing the providers of [input].
     */
    fun mapSections(input: HealthProvidersInput): GroveSectionList

    /**
     * The sheet explaining what connecting [provider] shares, continued through [actionSink].
     */
    fun mapExplainer(
        provider: HealthProvider,
        actionSink: ActionSink<HealthProvidersAction>,
    ): HealthProviderExplainerSheet

    /**
     * The dialog confirming that the connected [provider] should be connected again.
     */
    fun mapReconnectDialog(
        provider: HealthProvider,
        actionSink: ActionSink<HealthProvidersAction>,
    ): GroveAlertDialog

    /**
     * The dialog confirming that [provider] should be disconnected.
     */
    fun mapDisconnectDialog(
        provider: HealthProvider,
        actionSink: ActionSink<HealthProvidersAction>,
    ): GroveAlertDialog

    /**
     * The dialog saying that [provider] was connected and its history is being imported.
     */
    fun mapConnectedDialog(provider: HealthProvider): GroveAlertDialog

    /**
     * The message saying that [provider] was disconnected.
     */
    fun mapDisconnected(provider: HealthProvider): StringResource

    /**
     * The message describing [error].
     */
    fun mapError(error: Throwable): StringResource
}

/**
 * What the providers are presented from.
 *
 * @param state the connections and what is in progress
 * @param isProcessing whether a connection or disconnection the screen started is in progress
 * @param now the moment the relative times and the sync throttling are based on
 * @param actionSink receives the screen's interactions
 */
data class HealthProvidersInput(
    val state: HealthProviderManagerState,
    val isProcessing: Boolean,
    val now: Instant,
    val actionSink: ActionSink<HealthProvidersAction>,
)

/**
 * An intent raised by the wearable providers screen.
 */
sealed interface HealthProvidersAction {

    /**
     * The participant closed the screen.
     */
    data object Close : HealthProvidersAction

    /**
     * The participant chose [operation] for [provider].
     */
    data class OperationSelected(
        val provider: HealthProvider,
        val operation: HealthProviderOperation,
    ) : HealthProvidersAction

    /**
     * The participant continued from the explanation of connecting [provider].
     */
    data class ExplainerContinued(val provider: HealthProvider) : HealthProvidersAction

    /**
     * The participant closed the explanation without connecting.
     */
    data object ExplainerClosed : HealthProvidersAction

    /**
     * The participant confirmed connecting the connected [provider] again.
     */
    data class ReconnectConfirmed(val provider: HealthProvider) : HealthProvidersAction

    /**
     * The participant confirmed disconnecting [provider].
     */
    data class DisconnectConfirmed(val provider: HealthProvider) : HealthProvidersAction

    /**
     * The participant asked to read the privacy policy.
     */
    data object PrivacyPolicySelected : HealthProvidersAction
}

/**
 * What can be done with a provider.
 */
enum class HealthProviderOperation(@StringRes val title: Int) {
    Connect(title = MHCStrings.health_provider_connect),
    Reconnect(title = MHCStrings.health_provider_reconnect),
    Sync(title = MHCStrings.health_provider_sync_now),
    Disconnect(title = MHCStrings.health_provider_disconnect),
}

/**
 * Default [HealthProvidersMapper] implementation.
 */
@Suppress("detekt:TooManyFunctions")
class HealthProvidersMapperImpl : HealthProvidersMapper {

    override fun mapAppBar(actionSink: ActionSink<HealthProvidersAction>) = groveAppBar {
        close { actionSink.push(HealthProvidersAction.Close) }
        title(MHCStrings.health_providers_title)
    }

    override fun mapSections(input: HealthProvidersInput) = groveSectionList {
        section(key = HEADER_KEY) {
            subtitle(MHCStrings.health_providers_header)
        }
        input.state.availableProviders.forEach { provider ->
            section(key = provider.id) {
                provider(provider = provider, input = input)
            }
        }
        section(key = FOOTER_KEY) {
            footer(MHCStrings.health_providers_footer)
        }
    }

    private fun GroveSectionBuilderScope.provider(
        provider: HealthProvider,
        input: HealthProvidersInput,
    ) {
        val connection = input.state.connection(provider = provider)
        val displayState = connection?.displayState ?: DisplayState.NotConnected
        val isConnecting = input.state.connectingProvider == provider
        val isSyncing = provider in input.state.syncingProviders
        val isBusy = input.isProcessing || input.state.connectingProvider != null
        card(key = provider.id) {
            row(
                key = "${provider.id}-status",
                content = HealthProviderStatusRow(
                    name = provider.displayName,
                    status = status(
                        provider = provider,
                        displayState = displayState,
                        isConnecting = isConnecting,
                        isSyncing = isSyncing,
                        now = input.now,
                    ),
                    notes = notes(provider = provider, connection = connection, input = input),
                    isWarning = displayState is DisplayState.AuthFailed || displayState is DisplayState.SyncProblems,
                    isInProgress = isConnecting || isSyncing || displayState == DisplayState.Importing,
                ),
            )
            operations(connection = connection, displayState = displayState, isConnecting = isConnecting)
                .forEach { operation ->
                    row(
                        row = CardRow(
                            key = "${provider.id}-${operation.name}",
                            content = HealthProviderActionRow(
                                title = StringResource(operation.title),
                                isDestructive = operation == HealthProviderOperation.Disconnect,
                                // Nothing is offered before the connection documents were read.
                                isEnabled = input.state.isLoaded && when (operation) {
                                    HealthProviderOperation.Sync -> input.state.canRequestSync(provider = provider, now = input.now)
                                    else -> !isBusy
                                },
                                onClick = {
                                    input.actionSink.push(
                                        HealthProvidersAction.OperationSelected(provider = provider, operation = operation),
                                    )
                                },
                            ),
                        ),
                    )
                }
        }
    }

    /**
     * The operations offered for a provider in [displayState], in display order.
     */
    private fun operations(
        connection: HealthProviderConnection?,
        displayState: DisplayState,
        isConnecting: Boolean,
    ): List<HealthProviderOperation> {
        if (isConnecting) return emptyList()
        return when (displayState) {
            DisplayState.NotConnected -> listOf(HealthProviderOperation.Connect)
            DisplayState.AuthFailed -> listOf(HealthProviderOperation.Reconnect, HealthProviderOperation.Disconnect)
            DisplayState.Importing -> listOf(HealthProviderOperation.Disconnect)
            is DisplayState.Synced, is DisplayState.SyncProblems -> buildList {
                add(HealthProviderOperation.Sync)
                // A connected provider can be connected again to grant the scopes not granted at first.
                if (connection?.missingScopes.orEmpty().isNotEmpty()) add(HealthProviderOperation.Reconnect)
                add(HealthProviderOperation.Disconnect)
            }
        }
    }

    private fun status(
        provider: HealthProvider,
        displayState: DisplayState,
        isConnecting: Boolean,
        isSyncing: Boolean,
        now: Instant,
    ): StringResource = when {
        isConnecting -> StringResource(MHCStrings.health_provider_status_connecting)
        isSyncing -> StringResource(MHCStrings.health_provider_status_syncing)
        else -> when (displayState) {
            DisplayState.NotConnected -> StringResource(MHCStrings.health_provider_status_not_connected)
            DisplayState.Importing -> StringResource(MHCStrings.health_provider_status_importing)
            is DisplayState.Synced -> displayState.lastSyncAt
                ?.let { lastSynced(lastSyncAt = it, now = now) }
                ?: StringResource(MHCStrings.health_provider_status_not_synced_yet)
            is DisplayState.SyncProblems -> if (displayState.error == HealthProviderConnection.SyncError.ProviderUnavailable) {
                StringResource(MHCStrings.health_provider_status_sync_problems_unavailable, provider.displayName)
            } else {
                StringResource(MHCStrings.health_provider_status_sync_problems)
            }
            DisplayState.AuthFailed -> StringResource(MHCStrings.health_provider_status_auth_failed, provider.displayName)
        }
    }

    private fun lastSynced(lastSyncAt: Instant, now: Instant): StringResource {
        val elapsed = Duration.between(lastSyncAt, now).coerceAtLeast(Duration.ZERO)
        return when {
            elapsed < Duration.ofMinutes(1) -> StringResource(MHCStrings.health_provider_status_last_synced_just_now)
            elapsed < Duration.ofHours(1) ->
                StringResource.quantity(MHCPlurals.health_provider_status_last_synced_minutes, elapsed.toMinutes().toInt())
            elapsed < Duration.ofDays(1) ->
                StringResource.quantity(MHCPlurals.health_provider_status_last_synced_hours, elapsed.toHours().toInt())
            else -> StringResource.quantity(MHCPlurals.health_provider_status_last_synced_days, elapsed.toDays().toInt())
        }
    }

    private fun notes(
        provider: HealthProvider,
        connection: HealthProviderConnection?,
        input: HealthProvidersInput,
    ): List<StringResource> {
        if (connection == null || !connection.isConnected) {
            return listOfNotNull(provider.connectionHint?.let { StringResource(it) })
        }
        return buildList {
            if (!provider.receivesPushUpdates) add(StringResource(MHCStrings.health_provider_note_updates_daily))
            if (connection.missingScopes.isNotEmpty()) add(StringResource(MHCStrings.health_provider_note_missing_scopes))
            val isThrottled = input.state.isWithinSyncThrottleInterval(connection = connection, now = input.now)
            if (provider !in input.state.syncingProviders && isThrottled) {
                add(StringResource(MHCStrings.health_provider_note_synced_recently))
            }
        }
    }

    override fun mapExplainer(
        provider: HealthProvider,
        actionSink: ActionSink<HealthProvidersAction>,
    ) = HealthProviderExplainerSheet(
        appBar = groveAppBar {
            close { actionSink.push(HealthProvidersAction.ExplainerClosed) }
            title(StringResource(MHCStrings.health_provider_explainer_title, provider.displayName))
            action(
                content = AsyncTextButton(
                    title = StringResource(MHCStrings.health_provider_explainer_continue),
                    containerColor = { Colors.transparent },
                    textColor = { Colors.primary },
                    action = { actionSink.push(HealthProvidersAction.ExplainerContinued(provider = provider)) },
                ),
            )
        },
        data = StringResource(MHCStrings.health_provider_explainer_data, provider.displayName),
        sharedData = StringResource(provider.sharedData),
        source = StringResource(MHCStrings.health_provider_explainer_source, provider.displayName),
        duplicates = StringResource(MHCStrings.health_provider_explainer_duplicates, provider.displayName),
        disconnect = StringResource(MHCStrings.health_provider_explainer_disconnect),
        privacyPolicy = StringResource(MHCStrings.health_provider_explainer_privacy_policy),
        onPrivacyPolicySelected = { actionSink.push(HealthProvidersAction.PrivacyPolicySelected) },
    )

    override fun mapReconnectDialog(
        provider: HealthProvider,
        actionSink: ActionSink<HealthProvidersAction>,
    ) = GroveAlertDialog(
        title = StringResource(MHCStrings.health_provider_reconnect),
        message = StringResource(MHCStrings.health_provider_reconnect_message, provider.displayName),
        confirmButton = GroveAlertDialog.Button(
            title = StringResource(MHCStrings.health_provider_reconnect),
            action = { actionSink.push(HealthProvidersAction.ReconnectConfirmed(provider = provider)) },
        ),
        dismissButton = GroveAlertDialog.Button(
            title = StringResource(MHCStrings.health_provider_cancel),
            action = {},
        ),
    )

    override fun mapDisconnectDialog(
        provider: HealthProvider,
        actionSink: ActionSink<HealthProvidersAction>,
    ) = GroveAlertDialog(
        title = StringResource(MHCStrings.health_provider_disconnect_title, provider.displayName),
        // Withings can't revoke the backend's access, so the participant can only remove it in the
        // Withings app.
        message = StringResource(
            if (provider == HealthProvider.Withings) {
                MHCStrings.health_provider_disconnect_message_withings
            } else {
                MHCStrings.health_provider_disconnect_message
            },
            provider.displayName,
        ),
        confirmButton = GroveAlertDialog.Button(
            title = StringResource(MHCStrings.health_provider_disconnect),
            style = GroveAlertDialog.Button.Style.Destructive,
            action = { actionSink.push(HealthProvidersAction.DisconnectConfirmed(provider = provider)) },
        ),
        dismissButton = GroveAlertDialog.Button(
            title = StringResource(MHCStrings.health_provider_cancel),
            action = {},
        ),
    )

    override fun mapConnectedDialog(provider: HealthProvider) = GroveAlertDialog(
        title = StringResource(MHCStrings.health_provider_connected_title, provider.displayName),
        message = StringResource(MHCStrings.health_provider_connected_message, provider.displayName),
        confirmButton = GroveAlertDialog.Button(
            title = StringResource(MHCStrings.health_provider_ok),
            action = {},
        ),
    )

    override fun mapDisconnected(provider: HealthProvider) =
        StringResource(MHCStrings.health_provider_disconnected, provider.displayName)

    override fun mapError(error: Throwable): StringResource = when (error) {
        is HealthProviderError.Unreachable -> StringResource(MHCStrings.health_provider_error_unreachable, error.provider.displayName)
        is HealthProviderError.TimedOut -> StringResource(MHCStrings.health_provider_error_unreachable, error.provider.displayName)
        is HealthProviderError.Unsupported -> StringResource(MHCStrings.health_provider_error_unsupported, error.provider.displayName)
        is HealthProviderError.ConnectionFailed -> connectionFailure(provider = error.provider, reason = error.reason)
        else -> StringResource(MHCStrings.health_provider_error_generic)
    }

    private fun connectionFailure(
        provider: HealthProvider?,
        reason: HealthProviderRedirect.Reason,
    ): StringResource = when (reason) {
        HealthProviderRedirect.Reason.StateExpired -> StringResource(MHCStrings.health_provider_error_request_expired)
        HealthProviderRedirect.Reason.StorageFailed -> StringResource(MHCStrings.health_provider_error_connection_failed_later)
        HealthProviderRedirect.Reason.TokenExchangeFailed, is HealthProviderRedirect.Reason.ProviderError ->
            provider?.let { StringResource(MHCStrings.health_provider_error_provider_failed, it.displayName) }
                ?: StringResource(MHCStrings.health_provider_error_connection_failed)
        else -> StringResource(MHCStrings.health_provider_error_connection_failed)
    }

    private companion object {
        const val HEADER_KEY = "header"
        const val FOOTER_KEY = "footer"
    }
}
