//
// This source file is part of the My Heart Counts Android open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package edu.stanford.myheartcounts.healthproviders

import com.google.common.truth.Truth.assertThat
import edu.stanford.myheartcounts.MHCPlurals
import edu.stanford.myheartcounts.MHCStrings
import edu.stanford.myheartcounts.healthproviders.HealthProviderConnection.Status
import edu.stanford.myheartcounts.healthproviders.HealthProviderConnection.SyncError
import edu.stanford.myheartcounts.healthproviders.HealthProviderConnection.SyncStatus
import org.grovealliance.ui.ActionSource
import org.grovealliance.ui.GroveAlertDialog
import org.grovealliance.ui.StringResource
import org.junit.Test
import java.time.Duration
import java.time.Instant

class HealthProvidersMapperTest {

    private val mapper = HealthProvidersMapperImpl()
    private val pushedActions = mutableListOf<HealthProvidersAction>()
    private val actionSink = ActionSource<HealthProvidersAction> { pushedActions += it }.sink<HealthProvidersAction>()
    private val now = Instant.ofEpochSecond(1_800_000_000)

    @Test
    fun `lists every supported provider between the header and the footer`() {
        // when
        val sections = sections(state = HealthProviderManagerState(unsupportedProviders = setOf(HealthProvider.Oura)))

        // then
        assertThat(sections.sections.map { it.key }).containsExactly("header", "googleHealth", "withings", "footer").inOrder()
    }

    @Test
    fun `offers connecting a provider that isn't connected, with its hint`() {
        // when
        val section = sections(state = loaded()).provider(provider = HealthProvider.GoogleHealth)

        // then
        assertThat(section.statusRow().status).isEqualTo(StringResource(MHCStrings.health_provider_status_not_connected))
        assertThat(section.statusRow().notes)
            .containsExactly(StringResource(MHCStrings.health_provider_hint_google_health))
        assertThat(section.actionRows().map { it.title })
            .containsExactly(StringResource(MHCStrings.health_provider_connect))
        assertThat(section.actionRows().single().isEnabled).isTrue()
    }

    @Test
    fun `offers nothing before the connections were read`() {
        // when
        val section = sections(state = HealthProviderManagerState()).provider(provider = HealthProvider.Oura)

        // then
        assertThat(section.actionRows().single().isEnabled).isFalse()
    }

    @Test
    fun `shows the import of a new connection`() {
        // when
        val section = sections(state = loaded(connection(status = Status.Connected))).provider(provider = HealthProvider.Oura)

        // then
        assertThat(section.statusRow().status).isEqualTo(StringResource(MHCStrings.health_provider_status_importing))
        assertThat(section.statusRow().isInProgress).isTrue()
        assertThat(section.actionRows().map { it.title }).containsExactly(StringResource(MHCStrings.health_provider_disconnect))
    }

    @Test
    fun `shows when a provider last synced and offers syncing it`() {
        // given
        val connection = synced(provider = HealthProvider.GoogleHealth, lastSyncAt = now.minus(Duration.ofHours(3)))

        // when
        val section = sections(state = loaded(connection)).provider(provider = HealthProvider.GoogleHealth)

        // then
        assertThat(section.statusRow().status)
            .isEqualTo(StringResource.quantity(MHCPlurals.health_provider_status_last_synced_hours, 3))
        assertThat(section.statusRow().notes).containsExactly(StringResource(MHCStrings.health_provider_note_updates_daily))
        assertThat(section.actionRows().map { it.title }).containsExactly(
            StringResource(MHCStrings.health_provider_sync_now),
            StringResource(MHCStrings.health_provider_disconnect),
        ).inOrder()
        assertThat(section.actionRows().first().isEnabled).isTrue()
    }

    @Test
    fun `offers no sync shortly after the last one`() {
        // given
        val connection = synced(provider = HealthProvider.Oura, lastSyncAt = now).copy(lastSyncAttemptAt = now.minusSeconds(60))

        // when
        val section = sections(state = loaded(connection)).provider(provider = HealthProvider.Oura)

        // then
        assertThat(section.statusRow().status).isEqualTo(StringResource(MHCStrings.health_provider_status_last_synced_just_now))
        assertThat(section.statusRow().notes).containsExactly(StringResource(MHCStrings.health_provider_note_synced_recently))
        assertThat(section.actionRows().first().isEnabled).isFalse()
    }

    @Test
    fun `offers reconnecting a provider missing scopes`() {
        // given
        val connection = synced(provider = HealthProvider.GoogleHealth, lastSyncAt = now)
            .copy(scopes = listOf("https://www.googleapis.com/auth/googlehealth.sleep.readonly"))

        // when
        val section = sections(state = loaded(connection)).provider(provider = HealthProvider.GoogleHealth)

        // then
        assertThat(section.statusRow().notes).contains(StringResource(MHCStrings.health_provider_note_missing_scopes))
        assertThat(section.actionRows().map { it.title }).containsExactly(
            StringResource(MHCStrings.health_provider_sync_now),
            StringResource(MHCStrings.health_provider_reconnect),
            StringResource(MHCStrings.health_provider_disconnect),
        ).inOrder()
    }

    @Test
    fun `warns about sync problems and an unavailable provider`() {
        // given
        val connection = synced(provider = HealthProvider.Withings, lastSyncAt = now)
            .copy(lastSyncStatus = SyncStatus.Error, lastError = SyncError.ProviderUnavailable)

        // when
        val row = sections(state = loaded(connection)).provider(provider = HealthProvider.Withings).statusRow()

        // then
        assertThat(row.status)
            .isEqualTo(StringResource(MHCStrings.health_provider_status_sync_problems_unavailable, "Withings"))
        assertThat(row.isWarning).isTrue()
    }

    @Test
    fun `offers reconnecting a provider whose access expired`() {
        // when
        val section = sections(state = loaded(connection(status = Status.Error))).provider(provider = HealthProvider.Oura)

        // then
        assertThat(section.statusRow().status).isEqualTo(StringResource(MHCStrings.health_provider_status_auth_failed, "Oura"))
        assertThat(section.actionRows().map { it.title }).containsExactly(
            StringResource(MHCStrings.health_provider_reconnect),
            StringResource(MHCStrings.health_provider_disconnect),
        ).inOrder()
    }

    @Test
    fun `shows a connection in progress and disables the other providers`() {
        // when
        val sections = sections(state = loaded().copy(connectingProvider = HealthProvider.Oura))

        // then
        assertThat(sections.provider(provider = HealthProvider.Oura).statusRow().status)
            .isEqualTo(StringResource(MHCStrings.health_provider_status_connecting))
        assertThat(sections.provider(provider = HealthProvider.Oura).actionRows()).isEmpty()
        assertThat(sections.provider(provider = HealthProvider.Withings).actionRows().single().isEnabled).isFalse()
    }

    @Test
    fun `reports the chosen operation through the action sink`() {
        // given
        val section = sections(state = loaded()).provider(provider = HealthProvider.Withings)

        // when
        section.actionRows().single().onClick()

        // then
        assertThat(pushedActions).containsExactly(
            HealthProvidersAction.OperationSelected(provider = HealthProvider.Withings, operation = HealthProviderOperation.Connect),
        )
    }

    @Test
    fun `mentions removing access in the Withings app when disconnecting Withings`() {
        // when
        val dialog = mapper.mapDisconnectDialog(provider = HealthProvider.Withings, actionSink = actionSink)
        dialog.confirmButton.action()

        // then
        assertThat(dialog.message)
            .isEqualTo(StringResource(MHCStrings.health_provider_disconnect_message_withings, "Withings"))
        assertThat(dialog.confirmButton.style).isEqualTo(GroveAlertDialog.Button.Style.Destructive)
        assertThat(pushedActions).containsExactly(HealthProvidersAction.DisconnectConfirmed(provider = HealthProvider.Withings))
    }

    @Test
    fun `describes each failure`() {
        // then
        assertThat(mapper.mapError(HealthProviderError.Unreachable(provider = HealthProvider.Oura)))
            .isEqualTo(StringResource(MHCStrings.health_provider_error_unreachable, "Oura"))
        assertThat(mapper.mapError(HealthProviderError.Unsupported(provider = HealthProvider.Oura)))
            .isEqualTo(StringResource(MHCStrings.health_provider_error_unsupported, "Oura"))
        assertThat(
            mapper.mapError(
                HealthProviderError.ConnectionFailed(provider = null, reason = HealthProviderRedirect.Reason.StateExpired),
            ),
        ).isEqualTo(StringResource(MHCStrings.health_provider_error_request_expired))
        assertThat(
            mapper.mapError(
                HealthProviderError.ConnectionFailed(
                    provider = HealthProvider.Withings,
                    reason = HealthProviderRedirect.Reason.ProviderError(value = "server_error"),
                ),
            ),
        ).isEqualTo(StringResource(MHCStrings.health_provider_error_provider_failed, "Withings"))
        assertThat(mapper.mapError(IllegalStateException()))
            .isEqualTo(StringResource(MHCStrings.health_provider_error_generic))
    }

    private fun sections(state: HealthProviderManagerState) = mapper.mapSections(
        input = HealthProvidersInput(state = state, isProcessing = false, now = now, actionSink = actionSink),
    )

    private fun loaded(vararg connections: HealthProviderConnection) =
        HealthProviderManagerState(connections = connections.toList())

    private fun connection(status: Status, provider: HealthProvider = HealthProvider.Oura) =
        HealthProviderConnection(provider = provider, status = status)

    private fun synced(provider: HealthProvider, lastSyncAt: Instant) = HealthProviderConnection(
        provider = provider,
        status = Status.Connected,
        lastSyncAt = lastSyncAt,
        lastSyncStatus = SyncStatus.Ok,
        initialSyncCompletedAt = lastSyncAt,
    )
}
