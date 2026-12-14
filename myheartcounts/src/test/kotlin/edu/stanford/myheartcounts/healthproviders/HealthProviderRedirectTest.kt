//
// This source file is part of the My Heart Counts Android open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package edu.stanford.myheartcounts.healthproviders

import com.google.common.truth.Truth.assertThat
import edu.stanford.myheartcounts.healthproviders.HealthProviderRedirect.Connected
import edu.stanford.myheartcounts.healthproviders.HealthProviderRedirect.Failed
import edu.stanford.myheartcounts.healthproviders.HealthProviderRedirect.Reason
import org.junit.Test

class HealthProviderRedirectTest {

    @Test
    fun `parses a connection of each provider`() {
        // when
        val redirects = listOf("googleHealth", "oura", "withings").map { parse("myheartcounts://health-providers/$it/connected") }

        // then
        assertThat(redirects).containsExactly(
            Connected(provider = HealthProvider.GoogleHealth),
            Connected(provider = HealthProvider.Oura),
            Connected(provider = HealthProvider.Withings),
        ).inOrder()
    }

    @Test
    fun `parses the reason of a provider's failure`() {
        // given
        val cases = mapOf(
            "access_denied" to Reason.AccessDenied,
            "invalid_request" to Reason.InvalidRequest,
            "invalid_state" to Reason.InvalidState,
            "state_expired" to Reason.StateExpired,
            "token_exchange_failed" to Reason.TokenExchangeFailed,
            "storage_failed" to Reason.StorageFailed,
            "connection_failed" to Reason.ConnectionFailed,
            "invalid_scope" to Reason.ProviderError(value = "invalid_scope"),
        )

        cases.forEach { (rawValue, reason) ->
            // when
            val redirect = parse("myheartcounts://health-providers/oura/error?reason=$rawValue")

            // then
            assertThat(redirect).isEqualTo(Failed(provider = HealthProvider.Oura, reason = reason))
        }
    }

    @Test
    fun `parses failures without a provider`() {
        // when
        val redirects = listOf(
            "myheartcounts://health-providers/error?reason=invalid_state",
            "myheartcounts://health-providers/error",
            "myheartcounts://health-providers/error?reason=",
        ).map(::parse)

        // then
        assertThat(redirects).containsExactly(
            Failed(provider = null, reason = Reason.InvalidState),
            Failed(provider = null, reason = Reason.ConnectionFailed),
            Failed(provider = null, reason = Reason.ConnectionFailed),
        ).inOrder()
    }

    @Test
    fun `ignores a connection of an unknown provider but keeps its failure`() {
        // when
        val connected = parse("myheartcounts://health-providers/garmin/connected")
        val failed = parse("myheartcounts://health-providers/garmin/error?reason=access_denied")

        // then
        assertThat(connected).isNull()
        assertThat(failed).isEqualTo(Failed(provider = null, reason = Reason.AccessDenied))
    }

    @Test
    fun `rejects other URLs`() {
        // when
        val redirects = listOf(
            "otherapp://health-providers/oura/connected",
            "myheartcounts://somewhere-else/oura/connected",
            "https://myheartcounts.stanford.edu/health-providers/oura/connected",
            "myheartcounts://health-providers",
            "myheartcounts://health-providers/oura",
            "myheartcounts://health-providers/oura/somethingElse",
            "myheartcounts://health-providers/oura/connected/extra",
            "not a url",
        ).map(::parse)

        // then
        assertThat(redirects).containsExactly(null, null, null, null, null, null, null, null)
    }

    @Test
    fun `shows every failure but a denied access`() {
        // then
        assertThat(Reason.AccessDenied.isUserVisible).isFalse()
        assertThat(Reason.StateExpired.isUserVisible).isTrue()
        assertThat(Reason.ProviderError(value = "server_error").isUserVisible).isTrue()
    }

    private fun parse(url: String) = HealthProviderRedirect.parse(url = url)
}
