//
// This source file is part of the My Heart Counts Android open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package edu.stanford.myheartcounts.healthproviders

import com.google.common.truth.Truth.assertThat
import edu.stanford.myheartcounts.healthproviders.HealthProviderConnection.DisplayState
import edu.stanford.myheartcounts.healthproviders.HealthProviderConnection.Status
import edu.stanford.myheartcounts.healthproviders.HealthProviderConnection.SyncError
import edu.stanford.myheartcounts.healthproviders.HealthProviderConnection.SyncStatus
import org.junit.Test
import java.time.Instant
import java.util.Date

class HealthProviderConnectionTest {

    private val date = Instant.ofEpochSecond(1_800_000_000)

    @Test
    fun `reads a minimal document`() {
        // when
        val connection = HealthProviderConnection.fromDocument(documentId = "oura", data = mapOf("status" to "disconnected"))

        // then
        assertThat(connection).isEqualTo(HealthProviderConnection(provider = HealthProvider.Oura, status = Status.Disconnected))
        assertThat(connection?.displayState).isEqualTo(DisplayState.NotConnected)
    }

    @Test
    fun `reads a full document`() {
        // when
        val connection = HealthProviderConnection.fromDocument(
            documentId = "googleHealth",
            data = mapOf(
                "status" to "connected",
                "scopes" to listOf("https://www.googleapis.com/auth/googlehealth.sleep.readonly"),
                "connectedAt" to date,
                "lastSyncAt" to Date.from(date),
                "lastSyncAttemptAt" to date.toString(),
                "lastSyncStatus" to "ok",
                "lastError" to null,
                "initialSyncCompletedAt" to date,
            ),
        )

        // then
        assertThat(connection).isEqualTo(
            HealthProviderConnection(
                provider = HealthProvider.GoogleHealth,
                status = Status.Connected,
                scopes = listOf("https://www.googleapis.com/auth/googlehealth.sleep.readonly"),
                connectedAt = date,
                lastSyncAt = date,
                lastSyncAttemptAt = date,
                lastSyncStatus = SyncStatus.Ok,
                initialSyncCompletedAt = date,
            ),
        )
        assertThat(connection?.displayState).isEqualTo(DisplayState.Synced(lastSyncAt = date))
        assertThat(connection?.missingScopes).containsExactly(
            "googlehealth.activity_and_fitness.readonly",
            "googlehealth.health_metrics_and_measurements.readonly",
        )
    }

    @Test
    fun `reads nulls and unknown values`() {
        // when
        val connection = HealthProviderConnection.fromDocument(
            documentId = "withings",
            data = mapOf(
                "status" to "suspended",
                "scopes" to null,
                "connectedAt" to "not a date",
                "lastSyncStatus" to "pending",
                "lastError" to "quota_exceeded",
            ),
        )

        // then
        assertThat(connection?.status).isEqualTo(Status.Unknown(rawValue = "suspended"))
        assertThat(connection?.scopes).isEmpty()
        assertThat(connection?.connectedAt).isNull()
        assertThat(connection?.lastSyncStatus).isEqualTo(SyncStatus.Unknown(rawValue = "pending"))
        assertThat(connection?.lastError).isEqualTo(SyncError.Unknown(rawValue = "quota_exceeded"))
        assertThat(connection?.displayState).isEqualTo(DisplayState.NotConnected)
    }

    @Test
    fun `ignores documents of unknown providers and without a status`() {
        // then
        assertThat(HealthProviderConnection.fromDocument(documentId = "garmin", data = mapOf("status" to "connected"))).isNull()
        assertThat(HealthProviderConnection.fromDocument(documentId = "oura", data = emptyMap())).isNull()
    }

    @Test
    fun `presents each state`() {
        // given
        fun connection(
            status: Status = Status.Connected,
            lastSyncStatus: SyncStatus? = null,
            lastError: SyncError? = null,
            initialSyncCompletedAt: Instant? = null,
        ) = HealthProviderConnection(
            provider = HealthProvider.Oura,
            status = status,
            lastSyncAt = date,
            lastSyncStatus = lastSyncStatus,
            lastError = lastError,
            initialSyncCompletedAt = initialSyncCompletedAt,
        )

        // then
        assertThat(connection().displayState).isEqualTo(DisplayState.Importing)
        assertThat(connection(lastSyncStatus = SyncStatus.Ok, initialSyncCompletedAt = date).displayState)
            .isEqualTo(DisplayState.Synced(lastSyncAt = date))
        assertThat(
            connection(lastSyncStatus = SyncStatus.Error, lastError = SyncError.ProviderUnavailable, initialSyncCompletedAt = date)
                .displayState,
        ).isEqualTo(DisplayState.SyncProblems(error = SyncError.ProviderUnavailable))
        assertThat(connection(lastSyncStatus = SyncStatus.Error, lastError = SyncError.PartialFailure).displayState)
            .isEqualTo(DisplayState.SyncProblems(error = SyncError.PartialFailure))
        assertThat(connection(status = Status.Error, lastError = SyncError.AuthFailed).displayState)
            .isEqualTo(DisplayState.AuthFailed)
    }

    @Test
    fun `misses no scopes of providers without partial grants`() {
        // given
        val connection = HealthProviderConnection(provider = HealthProvider.Oura, status = Status.Connected, scopes = listOf("daily"))

        // then
        assertThat(connection.missingScopes).isEmpty()
    }

    @Test
    fun `misses no scopes without scope information`() {
        // given
        val connection = HealthProviderConnection(provider = HealthProvider.GoogleHealth, status = Status.Connected)

        // then
        assertThat(connection.missingScopes).isEmpty()
    }
}
