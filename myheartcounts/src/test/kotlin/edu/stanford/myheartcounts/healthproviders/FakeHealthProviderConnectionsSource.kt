//
// This source file is part of the My Heart Counts Android open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package edu.stanford.myheartcounts.healthproviders

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow

class FakeHealthProviderConnectionsSource : HealthProviderConnectionsSource {

    val connections = MutableStateFlow<List<HealthProviderConnection>>(emptyList())
    val requestedAccountIds = mutableListOf<String>()

    override fun connections(accountId: String): Flow<List<HealthProviderConnection>> {
        requestedAccountIds += accountId
        return connections
    }
}
