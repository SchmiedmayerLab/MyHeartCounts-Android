//
// This source file is part of the My Heart Counts Android open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package edu.stanford.myheartcounts.di

import edu.stanford.myheartcounts.consentrenewal.ConsentRenewalMapper
import edu.stanford.myheartcounts.consentrenewal.ConsentRenewalMapperImpl
import edu.stanford.myheartcounts.consentrenewal.ConsentRenewalProvider
import edu.stanford.myheartcounts.consentrenewal.ConsentRenewalProviderImpl
import edu.stanford.myheartcounts.consentrenewal.ConsentRenewalViewModel
import org.grovealliance.core.ConfigurationBuilder
import org.grovealliance.core.coroutines.Concurrency
import org.grovealliance.core.lifecycle.AppLifecycle
import org.grovealliance.core.viewmodel.viewModel

/**
 * Registers deciding when the consent has to be signed again, and the flow in which it is.
 */
fun ConfigurationBuilder.consentRenewalConfigurations() {
    module<ConsentRenewalProvider> {
        ConsentRenewalProviderImpl(
            studyBundleProvider = dependency(),
            account = dependency(),
            signing = dependency(),
            onboardingCompletion = dependency(),
            featureFlags = dependency(),
            variantProvider = dependency(),
            localeProvider = dependency(),
            appLifecycleState = dependency<AppLifecycle>().state,
            scope = dependency<Concurrency>().ioCoroutineScope(),
        )
    }
    factory<ConsentRenewalMapper> { ConsentRenewalMapperImpl(timeProvider = dependency()) }
    viewModel {
        ConsentRenewalViewModel(
            savedStateHandle = savedStateHandle(),
            account = dependency(),
            participantInformationSource = dependency(),
            consentHandler = dependency(),
            renewalProvider = dependency(),
            mapper = dependency(),
        )
    }
}
