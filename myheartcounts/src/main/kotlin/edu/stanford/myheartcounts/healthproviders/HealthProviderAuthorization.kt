//
// This source file is part of the My Heart Counts Android open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package edu.stanford.myheartcounts.healthproviders

import edu.stanford.myheartcounts.navigation.NavigationEvent
import edu.stanford.myheartcounts.navigation.Navigator
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

/**
 * The round trip through the browser in which the participant authorizes a provider.
 *
 * The authorization page opens in the participant's browser rather than inside the app, since
 * providers refuse embedded web views and the browser reuses the participant's existing sign-in.
 * The app hears back through the backend's redirect to [HealthProviderRedirect.CALLBACK_SCHEME],
 * which the activity hands to [handleRedirect]. The browser doesn't report being closed, so the
 * participant returning to the app without a redirect counts as cancelling; the activity reports
 * leaving and returning through [onAppBackgrounded] and [onAppForegrounded].
 */
interface HealthProviderAuthorization {

    /**
     * Opens [url] in the browser and waits for the backend's redirect, returning the URL
     * redirected to, or `null` if the participant came back without one.
     */
    suspend fun authorize(url: String): String?

    /**
     * Takes the redirect to [url], returning whether it was one of the backend's.
     */
    fun handleRedirect(url: String): Boolean

    /**
     * The app went to the background.
     */
    fun onAppBackgrounded()

    /**
     * The app came back to the foreground.
     */
    fun onAppForegrounded()
}

/**
 * Default [HealthProviderAuthorization] implementation, opening the browser through the
 * [navigator]. All of its functions are called on the main thread.
 *
 * @param redirectGracePeriod How long to wait for a redirect after the app came back, in case the
 * redirect arrives just after the app resumed.
 * @param timeout How long an authorization request stays valid at the backend; waiting longer is
 * pointless.
 */
class HealthProviderAuthorizationImpl(
    private val navigator: Navigator,
    private val redirectGracePeriod: Duration = 1.seconds,
    private val timeout: Duration = 15.minutes,
) : HealthProviderAuthorization {

    private var pending: CompletableDeferred<String?>? = null
    private var hasLeftApp = false
    private val returnedToApp = MutableSharedFlow<Unit>(extraBufferCapacity = 1)

    override suspend fun authorize(url: String): String? {
        pending?.complete(null)
        val deferred = CompletableDeferred<String?>()
        pending = deferred
        hasLeftApp = false
        return try {
            coroutineScope {
                val cancelOnReturn = launch(start = CoroutineStart.UNDISPATCHED) {
                    returnedToApp.first()
                    delay(redirectGracePeriod)
                    deferred.complete(null)
                }
                navigator.push(event = NavigationEvent.OpenUrl(url = url))
                withTimeoutOrNull(timeout) { deferred.await() }.also { cancelOnReturn.cancel() }
            }
        } finally {
            if (pending === deferred) pending = null
        }
    }

    override fun handleRedirect(url: String): Boolean {
        if (!isCallback(url = url)) return false
        // Without a pending authorization, such as after the process was recreated, the redirect
        // is still consumed: the connection documents tell what happened.
        pending?.complete(url)
        return true
    }

    override fun onAppBackgrounded() {
        if (pending != null) hasLeftApp = true
    }

    override fun onAppForegrounded() {
        if (pending != null && hasLeftApp) returnedToApp.tryEmit(Unit)
    }

    private fun isCallback(url: String): Boolean {
        val prefix = "${HealthProviderRedirect.CALLBACK_SCHEME}://${HealthProviderRedirect.CALLBACK_HOST}"
        return url.startsWith(prefix, ignoreCase = true) &&
            url.getOrNull(prefix.length).let { it == null || it == '/' || it == '?' }
    }
}
