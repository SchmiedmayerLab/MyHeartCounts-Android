//
// This source file is part of the My Heart Counts Android open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package edu.stanford.myheartcounts.healthproviders

import com.google.common.truth.Truth.assertThat
import com.google.firebase.functions.FirebaseFunctionsException.Code
import org.junit.Test

class HealthProviderErrorTest {

    private val provider = HealthProvider.Withings

    @Test
    fun `maps the callable's error codes`() {
        // then
        assertThat(from(Code.INVALID_ARGUMENT)).isEqualTo(HealthProviderError.Unsupported(provider = provider))
        assertThat(from(Code.FAILED_PRECONDITION)).isEqualTo(HealthProviderError.NotConnected)
        assertThat(from(Code.DEADLINE_EXCEEDED)).isEqualTo(HealthProviderError.TimedOut(provider = provider))
        listOf(Code.INTERNAL, Code.UNAVAILABLE, Code.RESOURCE_EXHAUSTED, Code.ABORTED, Code.UNKNOWN).forEach { code ->
            assertThat(from(code)).isEqualTo(HealthProviderError.Unreachable(provider = provider))
        }
        assertThat(from(Code.PERMISSION_DENIED)).isEqualTo(HealthProviderError.Generic)
    }

    private fun from(code: Code) = HealthProviderError.from(code = code, provider = provider)
}
