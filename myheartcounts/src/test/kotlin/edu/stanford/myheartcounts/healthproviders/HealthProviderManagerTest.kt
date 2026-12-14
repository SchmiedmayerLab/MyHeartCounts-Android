//
// This source file is part of the My Heart Counts Android open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package edu.stanford.myheartcounts.healthproviders

import com.google.common.truth.Truth.assertThat
import edu.stanford.myheartcounts.healthproviders.HealthProviderConnection.Status
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.grovealliance.account.AccountDetails
import org.grovealliance.account.AccountKeys
import org.grovealliance.account.FakeAccount
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class HealthProviderManagerTest {

    private val account = FakeAccount()
    private val connectionsSource = FakeHealthProviderConnectionsSource()
    private val functions = FakeHealthProviderFunctions()
    private val authorization = FakeHealthProviderAuthorization()

    @Test
    fun `follows the signed-in participant's connections`() = runTest(UnconfinedTestDispatcher()) {
        // given
        val manager = manager(scope = backgroundScope)
        val connection = HealthProviderConnection(provider = HealthProvider.Oura, status = Status.Connected)

        // when
        account.supplyUserDetails(details = details())
        connectionsSource.connections.value = listOf(connection)

        // then
        assertThat(connectionsSource.requestedAccountIds).containsExactly(ACCOUNT_ID)
        assertThat(manager.state.value.connections).containsExactly(connection)
        assertThat(manager.state.value.hasActiveConnection).isTrue()
    }

    @Test
    fun `forgets the connections once the participant signed out`() = runTest(UnconfinedTestDispatcher()) {
        // given
        val manager = manager(scope = backgroundScope)
        account.supplyUserDetails(details = details())

        // when
        account.removeUserDetails()

        // then
        assertThat(manager.state.value).isEqualTo(HealthProviderManagerState())
    }

    @Test
    fun `connects through the authorization the backend redirects back from`() = runTest(UnconfinedTestDispatcher()) {
        // given
        val manager = manager(scope = backgroundScope)
        authorization.callbackUrl = "myheartcounts://health-providers/withings/connected"

        // when
        val outcome = manager.connect(provider = HealthProvider.Withings)

        // then
        assertThat(authorization.authorizedUrls).containsExactly(FakeHealthProviderFunctions.AUTHORIZATION_URL)
        assertThat(outcome).isEqualTo(HealthProviderConnectOutcome.Connected(provider = HealthProvider.Withings))
        assertThat(manager.state.value.connectingProvider).isNull()
    }

    @Test
    fun `cancels when the participant came back without a redirect`() = runTest(UnconfinedTestDispatcher()) {
        // when
        val outcome = manager(scope = backgroundScope).connect(provider = HealthProvider.Oura)

        // then
        assertThat(outcome).isEqualTo(HealthProviderConnectOutcome.Cancelled)
    }

    @Test
    fun `cancels when the participant denied access`() = runTest(UnconfinedTestDispatcher()) {
        // given
        authorization.callbackUrl = "myheartcounts://health-providers/oura/error?reason=access_denied"

        // when
        val outcome = manager(scope = backgroundScope).connect(provider = HealthProvider.Oura)

        // then
        assertThat(outcome).isEqualTo(HealthProviderConnectOutcome.Cancelled)
    }

    @Test
    fun `fails with the reason the backend redirected with`() = runTest(UnconfinedTestDispatcher()) {
        // given
        val manager = manager(scope = backgroundScope)
        authorization.callbackUrl = "myheartcounts://health-providers/oura/error?reason=state_expired"

        // when
        val error = runCatching { manager.connect(provider = HealthProvider.Oura) }.exceptionOrNull()

        // then
        assertThat(error).isEqualTo(
            HealthProviderError.ConnectionFailed(provider = HealthProvider.Oura, reason = HealthProviderRedirect.Reason.StateExpired),
        )
    }

    @Test
    fun `fails on a redirect it can't read`() = runTest(UnconfinedTestDispatcher()) {
        // given
        val manager = manager(scope = backgroundScope)
        authorization.callbackUrl = "myheartcounts://health-providers/oura/unexpected"

        // when
        val error = runCatching { manager.connect(provider = HealthProvider.Oura) }.exceptionOrNull()

        // then
        assertThat(error).isEqualTo(
            HealthProviderError.ConnectionFailed(provider = HealthProvider.Oura, reason = HealthProviderRedirect.Reason.ConnectionFailed),
        )
    }

    @Test
    fun `hides a provider the backend doesn't support`() = runTest(UnconfinedTestDispatcher()) {
        // given
        val manager = manager(scope = backgroundScope)
        functions.authorizationUrlResult = Result.failure(HealthProviderError.Unsupported(provider = HealthProvider.Oura))

        // when
        val error = runCatching { manager.connect(provider = HealthProvider.Oura) }.exceptionOrNull()

        // then
        assertThat(error).isEqualTo(HealthProviderError.Unsupported(provider = HealthProvider.Oura))
        assertThat(manager.state.value.availableProviders).containsExactly(HealthProvider.GoogleHealth, HealthProvider.Withings)
        assertThat(manager.state.value.connectingProvider).isNull()
    }

    @Test
    fun `reports a sync as started when the backend timed out or the provider is no longer connected`() =
        runTest(UnconfinedTestDispatcher()) {
            // given
            val manager = manager(scope = backgroundScope)

            // when
            functions.syncResult = Result.failure(HealthProviderError.TimedOut(provider = HealthProvider.Oura))
            val timedOut = manager.sync(provider = HealthProvider.Oura)
            functions.syncResult = Result.failure(HealthProviderError.NotConnected)
            val notConnected = manager.sync(provider = HealthProvider.Oura)

            // then
            assertThat(timedOut).isEqualTo(HealthProviderSyncResult.Started)
            assertThat(notConnected).isEqualTo(HealthProviderSyncResult.Started)
            assertThat(manager.state.value.syncingProviders).isEmpty()
        }

    @Test
    fun `passes a throttled sync on`() = runTest(UnconfinedTestDispatcher()) {
        // given
        functions.syncResult = Result.success(HealthProviderSyncResult.Throttled)

        // when
        val result = manager(scope = backgroundScope).sync(provider = HealthProvider.Withings)

        // then
        assertThat(result).isEqualTo(HealthProviderSyncResult.Throttled)
    }

    @Test
    fun `disconnects every provider not known to be disconnected, ignoring failures`() = runTest(UnconfinedTestDispatcher()) {
        // given
        val manager = manager(scope = backgroundScope)
        account.supplyUserDetails(details = details())
        connectionsSource.connections.value = listOf(
            HealthProviderConnection(provider = HealthProvider.Oura, status = Status.Connected),
            HealthProviderConnection(provider = HealthProvider.Withings, status = Status.Error),
            HealthProviderConnection(provider = HealthProvider.GoogleHealth, status = Status.Disconnected),
        )
        functions.disconnectResults[HealthProvider.Oura] = Result.failure(HealthProviderError.Unreachable(provider = HealthProvider.Oura))

        // when
        manager.disconnectAll()

        // then
        assertThat(functions.disconnected).containsExactly(HealthProvider.Oura, HealthProvider.Withings).inOrder()
    }

    @Test
    fun `disconnects every provider before the connections were read`() = runTest(UnconfinedTestDispatcher()) {
        // when
        manager(scope = backgroundScope).disconnectAll()

        // then
        assertThat(functions.disconnected).containsExactlyElementsIn(HealthProvider.entries)
    }

    private fun manager(scope: CoroutineScope) = HealthProviderManagerImpl(
        account = account,
        connectionsSource = connectionsSource,
        functions = functions,
        authorization = authorization,
        scope = scope,
    )

    private fun details() = AccountDetails().apply {
        this[AccountKeys.accountId::class] = ACCOUNT_ID
    }

    private companion object {
        const val ACCOUNT_ID = "account-id"
    }
}
