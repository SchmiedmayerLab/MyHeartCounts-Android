//
// This source file is part of the My Heart Counts Android open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package edu.stanford.myheartcounts.healthproviders

import com.google.common.truth.Truth.assertThat
import edu.stanford.myheartcounts.account.EnableWearableProvidersKey
import edu.stanford.myheartcounts.featureflag.FeatureFlag
import edu.stanford.myheartcounts.featureflag.StoredFeatureFlags
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.grovealliance.account.AccountDetails
import org.grovealliance.account.FakeAccount
import org.grovealliance.storage.local.InMemoryKeyValueStorage
import org.junit.Test

class WearableProvidersAvailabilityTest {

    private val account = FakeAccount()
    private val featureFlags = StoredFeatureFlags(storage = InMemoryKeyValueStorage())

    @Test
    fun `is unavailable by default`() = runTest {
        // given
        account.supplyUserDetails(details = AccountDetails())

        // then
        assertThat(availability().isEnabled.first()).isFalse()
    }

    @Test
    fun `is available once the backend enabled it for the account`() = runTest {
        // given
        account.supplyUserDetails(details = AccountDetails().apply { this[EnableWearableProvidersKey::class] = true })

        // then
        assertThat(availability().isEnabled.first()).isTrue()
    }

    @Test
    fun `is available while the feature flag forces it`() = runTest {
        // given
        featureFlags.setEnabled(flag = FeatureFlag.WearableProviders, enabled = true)

        // then
        assertThat(availability().isEnabled.first()).isTrue()
    }

    private fun availability() = WearableProvidersAvailabilityImpl(account = account, featureFlags = featureFlags)
}
