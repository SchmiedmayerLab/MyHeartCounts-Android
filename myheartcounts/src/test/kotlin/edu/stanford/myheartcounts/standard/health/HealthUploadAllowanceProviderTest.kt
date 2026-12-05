//
// This source file is part of the My Heart Counts Android open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package edu.stanford.myheartcounts.standard.health

import com.google.common.truth.Truth.assertThat
import org.grovealliance.core.foundation.FakeTimeProvider
import org.grovealliance.storage.local.InMemoryKeyValueStorage
import org.junit.Test
import java.time.Duration

class HealthUploadAllowanceProviderTest {

    private val storage = InMemoryKeyValueStorage()
    private val timeProvider = FakeTimeProvider()
    private val powerState = FakeDevicePowerState()
    private val provider = HealthUploadAllowanceProviderImpl(
        storage = storage,
        timeProvider = timeProvider,
        powerState = powerState,
    )

    @Test
    fun `allows everything while charging`() {
        // given
        powerState.setCharging(charging = true)

        // when
        val allowance = provider.allowance()

        // then
        assertThat(allowance).isEqualTo(HealthUploadAllowance.Full)
    }

    @Test
    fun `allows nothing in battery saver even while charging`() {
        // given
        powerState.setCharging(charging = true)
        powerState.setPowerSaveMode(enabled = true)

        // when
        val allowance = provider.allowance()

        // then
        assertThat(allowance).isEqualTo(HealthUploadAllowance.None)
    }

    @Test
    fun `allows nothing on battery on a fresh install`() {
        // when
        val allowance = provider.allowance()

        // then
        assertThat(allowance).isEqualTo(HealthUploadAllowance.None)
    }

    @Test
    fun `allows limited progress on battery once a day passed without a complete upload`() {
        // given
        provider.allowance()
        timeProvider.advanceBy(duration = Duration.ofHours(25))

        // when
        val allowance = provider.allowance()

        // then
        assertThat(allowance).isEqualTo(HealthUploadAllowance.Limited)
    }

    @Test
    fun `allows nothing on battery within a day of a complete upload`() {
        // given
        timeProvider.advanceBy(duration = Duration.ofDays(3))
        provider.recordCompleteUpload()
        timeProvider.advanceBy(duration = Duration.ofHours(23))

        // when
        val allowance = provider.allowance()

        // then
        assertThat(allowance).isEqualTo(HealthUploadAllowance.None)
    }

    @Test
    fun `allows limited progress on battery once a complete upload is over a day old`() {
        // given
        provider.recordCompleteUpload()
        timeProvider.advanceBy(duration = Duration.ofHours(25))

        // when
        val allowance = provider.allowance()

        // then
        assertThat(allowance).isEqualTo(HealthUploadAllowance.Limited)
    }
}
