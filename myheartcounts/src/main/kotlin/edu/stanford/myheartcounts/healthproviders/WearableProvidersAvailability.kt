//
// This source file is part of the My Heart Counts Android open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package edu.stanford.myheartcounts.healthproviders

import edu.stanford.myheartcounts.account.enableWearableProviders
import edu.stanford.myheartcounts.featureflag.FeatureFlag
import edu.stanford.myheartcounts.featureflag.FeatureFlags
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import org.grovealliance.account.Account

/**
 * Whether the participant can connect wearable providers.
 */
interface WearableProvidersAvailability {

    /**
     * Whether connecting providers is offered, emitted again whenever it changes.
     */
    val isEnabled: Flow<Boolean>
}

/**
 * Default [WearableProvidersAvailability] implementation: offered once the backend enabled it for
 * the participant's account, until the backend of every region supports it, or when the
 * [FeatureFlag.WearableProviders] flag forces it on this device.
 */
class WearableProvidersAvailabilityImpl(
    account: Account,
    featureFlags: FeatureFlags,
) : WearableProvidersAvailability {

    private val isForced = featureFlags.isEnabled(flag = FeatureFlag.WearableProviders)

    override val isEnabled: Flow<Boolean> = account.details
        .map { details -> isForced || details?.enableWearableProviders == true }
        .distinctUntilChanged()
}
