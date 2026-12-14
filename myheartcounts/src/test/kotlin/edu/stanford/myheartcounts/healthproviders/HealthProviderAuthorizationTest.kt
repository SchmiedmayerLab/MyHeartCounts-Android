//
// This source file is part of the My Heart Counts Android open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package edu.stanford.myheartcounts.healthproviders

import com.google.common.truth.Truth.assertThat
import edu.stanford.myheartcounts.navigation.FakeNavigator
import edu.stanford.myheartcounts.navigation.NavigationEvent
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Test
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

@OptIn(ExperimentalCoroutinesApi::class)
class HealthProviderAuthorizationTest {

    private val navigator = FakeNavigator()
    private val authorization = HealthProviderAuthorizationImpl(navigator = navigator)

    @Test
    fun `opens the authorization in the browser`() = runTest {
        // when
        backgroundScope.async { authorization.authorize(url = URL) }
        runCurrent()

        // then
        assertThat(navigator.pushedEvents).containsExactly(NavigationEvent.OpenUrl(url = URL))
    }

    @Test
    fun `returns the backend's redirect`() = runTest {
        // given
        val result = async { authorization.authorize(url = URL) }
        runCurrent()
        authorization.onAppBackgrounded()

        // when
        val isHandled = authorization.handleRedirect(url = REDIRECT)
        authorization.onAppForegrounded()

        // then
        assertThat(isHandled).isTrue()
        assertThat(result.await()).isEqualTo(REDIRECT)
    }

    @Test
    fun `waits briefly for a redirect after the app came back`() = runTest {
        // given
        val result = async { authorization.authorize(url = URL) }
        runCurrent()
        authorization.onAppBackgrounded()
        authorization.onAppForegrounded()

        // when
        advanceTimeBy(500.milliseconds)
        authorization.handleRedirect(url = REDIRECT)

        // then
        assertThat(result.await()).isEqualTo(REDIRECT)
    }

    @Test
    fun `cancels when the participant came back without a redirect`() = runTest {
        // given
        val result = async { authorization.authorize(url = URL) }
        runCurrent()
        authorization.onAppBackgrounded()

        // when
        authorization.onAppForegrounded()
        advanceTimeBy(2.seconds)

        // then
        assertThat(result.isCompleted).isTrue()
        assertThat(result.await()).isNull()
    }

    @Test
    fun `keeps waiting while the app never left`() = runTest {
        // given
        val result = async { authorization.authorize(url = URL) }
        runCurrent()

        // when
        authorization.onAppForegrounded()
        advanceTimeBy(2.seconds)

        // then
        assertThat(result.isCompleted).isFalse()
        result.cancel()
    }

    @Test
    fun `gives up once the authorization request expired`() = runTest {
        // given
        val result = async { authorization.authorize(url = URL) }

        // when
        advanceTimeBy(16.minutes)

        // then
        assertThat(result.await()).isNull()
    }

    @Test
    fun `consumes the backend's redirects only`() {
        // then
        assertThat(authorization.handleRedirect(url = REDIRECT)).isTrue()
        assertThat(authorization.handleRedirect(url = "myheartcounts://health-providers/error")).isTrue()
        assertThat(authorization.handleRedirect(url = "myheartcounts://health-providers-other/oura/connected")).isFalse()
        assertThat(authorization.handleRedirect(url = "https://example.com")).isFalse()
    }

    private companion object {
        const val URL = "https://provider.example/authorize"
        const val REDIRECT = "myheartcounts://health-providers/oura/connected"
    }
}
