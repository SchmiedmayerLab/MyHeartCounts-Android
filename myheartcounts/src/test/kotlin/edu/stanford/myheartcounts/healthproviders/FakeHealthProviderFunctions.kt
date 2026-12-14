//
// This source file is part of the My Heart Counts Android open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package edu.stanford.myheartcounts.healthproviders

class FakeHealthProviderFunctions : HealthProviderFunctions {

    var authorizationUrlResult: Result<String> = Result.success(AUTHORIZATION_URL)
    var disconnectResults = mutableMapOf<HealthProvider, Result<Unit>>()
    var syncResult: Result<HealthProviderSyncResult> = Result.success(HealthProviderSyncResult.Started)

    val disconnected = mutableListOf<HealthProvider>()

    override suspend fun authorizationUrl(provider: HealthProvider): String = authorizationUrlResult.getOrThrow()

    override suspend fun disconnect(provider: HealthProvider) {
        disconnected += provider
        disconnectResults[provider]?.getOrThrow()
    }

    override suspend fun sync(provider: HealthProvider): HealthProviderSyncResult = syncResult.getOrThrow()

    companion object {
        const val AUTHORIZATION_URL = "https://provider.example/authorize"
    }
}
