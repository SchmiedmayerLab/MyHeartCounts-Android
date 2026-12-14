//
// This source file is part of the My Heart Counts Android open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package edu.stanford.myheartcounts.healthproviders

import kotlinx.coroutines.flow.MutableStateFlow

class FakeHealthProviderManager(
    state: HealthProviderManagerState = HealthProviderManagerState(),
) : HealthProviderManager {

    override val state = MutableStateFlow(state)

    var connectResult: Result<HealthProviderConnectOutcome> =
        Result.success(HealthProviderConnectOutcome.Cancelled)
    var disconnectResult: Result<Unit> = Result.success(Unit)
    var syncResult: Result<HealthProviderSyncResult> = Result.success(HealthProviderSyncResult.Started)

    val connected = mutableListOf<HealthProvider>()
    val disconnected = mutableListOf<HealthProvider>()
    val synced = mutableListOf<HealthProvider>()
    var disconnectAllCount = 0
        private set

    override suspend fun connect(provider: HealthProvider): HealthProviderConnectOutcome {
        connected += provider
        return connectResult.getOrThrow()
    }

    override suspend fun disconnect(provider: HealthProvider) {
        disconnected += provider
        disconnectResult.getOrThrow()
    }

    override suspend fun disconnectAll() {
        disconnectAllCount++
    }

    override suspend fun sync(provider: HealthProvider): HealthProviderSyncResult {
        synced += provider
        return syncResult.getOrThrow()
    }
}
