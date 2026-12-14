//
// This source file is part of the My Heart Counts Android open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package edu.stanford.myheartcounts.healthproviders

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.job
import kotlinx.coroutines.launch
import org.grovealliance.account.Account
import org.grovealliance.account.accountId
import org.grovealliance.core.logging.groveLogger
import java.time.Duration
import java.time.Instant
import kotlin.time.Duration.Companion.minutes

/**
 * Connects, syncs and disconnects the signed-in participant's providers, and follows their
 * connections.
 */
interface HealthProviderManager {

    /**
     * The connections and what is in progress, emitted again whenever either changes. Starts over
     * whenever another participant signs in.
     */
    val state: StateFlow<HealthProviderManagerState>

    /**
     * Connects [provider], or reconnects it, through the participant's browser.
     *
     * @throws HealthProviderError if the connection failed.
     */
    suspend fun connect(provider: HealthProvider): HealthProviderConnectOutcome

    /**
     * Disconnects [provider]. Data already imported is kept.
     *
     * @throws HealthProviderError if disconnecting failed.
     */
    suspend fun disconnect(provider: HealthProvider)

    /**
     * Disconnects every provider that might be connected, ignoring failures.
     *
     * Used when withdrawing from the study, since the backend only disconnects providers itself
     * when the account is deleted.
     */
    suspend fun disconnectAll()

    /**
     * Requests a manual sync of [provider]'s data.
     *
     * @throws HealthProviderError if the sync couldn't be requested.
     */
    suspend fun sync(provider: HealthProvider): HealthProviderSyncResult
}

/**
 * How connecting a provider ended without failing.
 */
sealed interface HealthProviderConnectOutcome {

    /**
     * [provider] was connected; usually the one asked for, but the redirect decides.
     */
    data class Connected(val provider: HealthProvider) : HealthProviderConnectOutcome

    /**
     * The participant cancelled, or denied access on the provider's consent page.
     */
    data object Cancelled : HealthProviderConnectOutcome
}

/**
 * The participant's provider connections and what is in progress.
 *
 * @property connections The connection documents, or `null` until they were read.
 * @property connectingProvider The provider whose authorization is in progress.
 * @property syncingProviders The providers whose manual sync is in progress.
 * @property unsupportedProviders The providers the backend rejected as unknown; these are hidden.
 */
data class HealthProviderManagerState(
    val connections: List<HealthProviderConnection>? = null,
    val connectingProvider: HealthProvider? = null,
    val syncingProviders: Set<HealthProvider> = emptySet(),
    val unsupportedProviders: Set<HealthProvider> = emptySet(),
) {

    /**
     * Whether the connection documents have been read.
     */
    val isLoaded: Boolean get() = connections != null

    /**
     * The providers that can be connected.
     */
    val availableProviders: List<HealthProvider>
        get() = HealthProvider.entries.filterNot { it in unsupportedProviders }

    /**
     * Whether any provider is connected.
     */
    val hasActiveConnection: Boolean get() = connections.orEmpty().any { it.isConnected }

    /**
     * The connection to [provider], or `null` if it was never connected.
     */
    fun connection(provider: HealthProvider): HealthProviderConnection? =
        connections.orEmpty().firstOrNull { it.provider == provider }

    /**
     * Whether a manual sync of [provider] can be requested at [now].
     */
    fun canRequestSync(provider: HealthProvider, now: Instant): Boolean {
        val connection = connection(provider = provider) ?: return false
        return connection.isConnected &&
            provider !in syncingProviders &&
            !isWithinSyncThrottleInterval(connection = connection, now = now)
    }

    /**
     * Whether a sync of [connection] was attempted so recently at [now] that the backend would
     * throttle another one.
     */
    fun isWithinSyncThrottleInterval(connection: HealthProviderConnection, now: Instant): Boolean {
        val lastAttempt = connection.lastSyncAttemptAt ?: return false
        return Duration.between(lastAttempt, now) < SYNC_THROTTLE_INTERVAL
    }

    companion object {
        /**
         * How long the backend throttles manual syncs for.
         */
        val SYNC_THROTTLE_INTERVAL: Duration = Duration.ofMinutes(15)
    }
}

/**
 * Default [HealthProviderManager] implementation, following the connections of whoever is signed
 * in to the [account] in [scope].
 */
class HealthProviderManagerImpl(
    account: Account,
    connectionsSource: HealthProviderConnectionsSource,
    private val functions: HealthProviderFunctions,
    private val authorization: HealthProviderAuthorization,
    private val scope: CoroutineScope,
) : HealthProviderManager {

    private val logger by groveLogger()
    private val mutableState = MutableStateFlow(HealthProviderManagerState())
    private var connectJob: Job? = null

    override val state = mutableState.asStateFlow()

    init {
        account.details
            .map { it?.accountId }
            .distinctUntilChanged()
            .onEach {
                // Anything still in progress belongs to the previous account.
                connectJob?.cancel()
                connectJob = null
                mutableState.value = HealthProviderManagerState()
            }
            .flatMapLatest { accountId ->
                if (accountId == null) flowOf(null) else connectionsSource.connections(accountId = accountId)
            }
            .onEach { connections -> mutableState.update { it.copy(connections = connections) } }
            .launchIn(scope)
    }

    override suspend fun connect(provider: HealthProvider): HealthProviderConnectOutcome {
        connectJob?.cancel()
        val job = currentCoroutineContext().job
        connectJob = job
        mutableState.update { it.copy(connectingProvider = provider) }
        try {
            return performConnect(provider = provider)
        } finally {
            if (connectJob === job) {
                connectJob = null
                mutableState.update { it.copy(connectingProvider = null) }
            }
        }
    }

    private suspend fun performConnect(provider: HealthProvider): HealthProviderConnectOutcome {
        logger.i { "connect_started provider=${provider.id}" }
        val url = tracked(provider = provider) { functions.authorizationUrl(provider = provider) }
        val callbackUrl = authorization.authorize(url = url)
        if (callbackUrl == null) {
            logger.i { "connect_cancelled provider=${provider.id}" }
            return HealthProviderConnectOutcome.Cancelled
        }
        return when (val redirect = HealthProviderRedirect.parse(url = callbackUrl)) {
            // A redirect for another provider is honored as well; the connection documents are
            // what counts anyway.
            is HealthProviderRedirect.Connected -> {
                logger.i { "connect_succeeded provider=${redirect.provider.id}" }
                HealthProviderConnectOutcome.Connected(provider = redirect.provider)
            }
            is HealthProviderRedirect.Failed -> {
                val failedProvider = redirect.provider ?: provider
                logger.w { "connect_failed provider=${failedProvider.id} reason=${redirect.reason.logValue}" }
                if (!redirect.reason.isUserVisible) return HealthProviderConnectOutcome.Cancelled
                throw HealthProviderError.ConnectionFailed(provider = redirect.provider, reason = redirect.reason)
            }
            null -> {
                logger.e { "connect_failed provider=${provider.id} reason=unparseable_redirect" }
                throw HealthProviderError.ConnectionFailed(
                    provider = provider,
                    reason = HealthProviderRedirect.Reason.ConnectionFailed,
                )
            }
        }
    }

    override suspend fun disconnect(provider: HealthProvider) {
        logger.i { "disconnect provider=${provider.id}" }
        tracked(provider = provider) { functions.disconnect(provider = provider) }
    }

    override suspend fun disconnectAll() {
        val current = state.value
        val providers = current.availableProviders.filter { provider ->
            // Without the connection documents, everything is disconnected; disconnecting is
            // idempotent.
            !current.isLoaded ||
                current.connection(provider = provider)?.let { it.status != HealthProviderConnection.Status.Disconnected } == true
        }
        providers.forEach { provider ->
            try {
                disconnect(provider = provider)
            } catch (error: HealthProviderError) {
                logger.e(error) { "Failed to disconnect ${provider.id}." }
            }
        }
    }

    override suspend fun sync(provider: HealthProvider): HealthProviderSyncResult {
        if (provider in state.value.syncingProviders) return HealthProviderSyncResult.Started
        mutableState.update { it.copy(syncingProviders = it.syncingProviders + provider) }
        val indicatorTimeout = scope.launch {
            delay(SYNC_INDICATOR_TIMEOUT)
            mutableState.update { it.copy(syncingProviders = it.syncingProviders - provider) }
        }
        return try {
            tracked(provider = provider) { functions.sync(provider = provider) }
                .also { logger.i { "sync_requested provider=${provider.id} result=$it" } }
        } catch (_: HealthProviderError.NotConnected) {
            // The connection document catches up with the backend's state.
            HealthProviderSyncResult.Started
        } catch (_: HealthProviderError.TimedOut) {
            // The sync keeps running at the backend; its outcome arrives through the connection
            // document.
            HealthProviderSyncResult.Started
        } finally {
            indicatorTimeout.cancel()
            mutableState.update { it.copy(syncingProviders = it.syncingProviders - provider) }
        }
    }

    /**
     * Runs [call] about [provider], hiding the provider once the backend rejects it as unknown.
     */
    private suspend fun <T> tracked(provider: HealthProvider, call: suspend () -> T): T = try {
        call()
    } catch (error: HealthProviderError.Unsupported) {
        mutableState.update { it.copy(unsupportedProviders = it.unsupportedProviders + provider) }
        throw error
    }

    private companion object {
        /**
         * How long a manual sync is shown as in progress, at most.
         */
        val SYNC_INDICATOR_TIMEOUT = 2.minutes
    }
}
