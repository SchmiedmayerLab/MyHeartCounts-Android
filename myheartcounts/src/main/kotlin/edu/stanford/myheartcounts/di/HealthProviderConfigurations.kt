//
// This source file is part of the My Heart Counts Android open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package edu.stanford.myheartcounts.di

import edu.stanford.myheartcounts.healthproviders.FirestoreHealthProviderConnectionsSource
import edu.stanford.myheartcounts.healthproviders.HealthProviderAuthorization
import edu.stanford.myheartcounts.healthproviders.HealthProviderAuthorizationImpl
import edu.stanford.myheartcounts.healthproviders.HealthProviderConnectionsSource
import edu.stanford.myheartcounts.healthproviders.HealthProviderFunctions
import edu.stanford.myheartcounts.healthproviders.HealthProviderFunctionsImpl
import edu.stanford.myheartcounts.healthproviders.HealthProviderManager
import edu.stanford.myheartcounts.healthproviders.HealthProviderManagerImpl
import edu.stanford.myheartcounts.healthproviders.HealthProvidersMapper
import edu.stanford.myheartcounts.healthproviders.HealthProvidersMapperImpl
import edu.stanford.myheartcounts.healthproviders.WearableProvidersAvailability
import edu.stanford.myheartcounts.healthproviders.WearableProvidersAvailabilityImpl
import org.grovealliance.core.ConfigurationBuilder
import org.grovealliance.core.coroutines.Concurrency

/**
 * Registers connecting wearable providers: whether it is offered, the connections, the browser
 * round trip and the screen's presentation.
 */
fun ConfigurationBuilder.healthProviderConfigurations() {
    singleton<WearableProvidersAvailability> {
        WearableProvidersAvailabilityImpl(
            account = dependency(),
            featureFlags = dependency(),
        )
    }
    singleton<HealthProviderFunctions> { HealthProviderFunctionsImpl(firestore = dependency()) }
    singleton<HealthProviderConnectionsSource> { FirestoreHealthProviderConnectionsSource(firestore = dependency()) }
    singleton<HealthProviderAuthorization> { HealthProviderAuthorizationImpl(navigator = dependency()) }
    singleton<HealthProviderManager> {
        HealthProviderManagerImpl(
            account = dependency(),
            connectionsSource = dependency(),
            functions = dependency(),
            authorization = dependency(),
            scope = dependency<Concurrency>().ioCoroutineScope(),
        )
    }
    factory<HealthProvidersMapper> { HealthProvidersMapperImpl() }
}
