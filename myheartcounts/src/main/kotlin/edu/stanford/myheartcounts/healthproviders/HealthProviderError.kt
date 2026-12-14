//
// This source file is part of the My Heart Counts Android open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package edu.stanford.myheartcounts.healthproviders

import com.google.firebase.functions.FirebaseFunctionsException

/**
 * Why connecting, syncing or disconnecting a provider failed.
 */
sealed class HealthProviderError : Exception() {

    /**
     * The backend or [provider] couldn't be reached.
     */
    data class Unreachable(val provider: HealthProvider) : HealthProviderError()

    /**
     * The authorization ended in [reason]; [provider] is `null` if the backend couldn't tell which
     * one it was.
     */
    data class ConnectionFailed(
        val provider: HealthProvider?,
        val reason: HealthProviderRedirect.Reason,
    ) : HealthProviderError()

    /**
     * The backend doesn't support [provider], most likely because it is older than the app.
     */
    data class Unsupported(val provider: HealthProvider) : HealthProviderError()

    /**
     * The provider isn't connected (anymore).
     */
    data object NotConnected : HealthProviderError()

    /**
     * The backend didn't respond in time about [provider].
     */
    data class TimedOut(val provider: HealthProvider) : HealthProviderError()

    /**
     * Any other failure.
     */
    data object Generic : HealthProviderError()

    companion object {

        /**
         * The error a callable about [provider] failing with [code] stands for.
         */
        fun from(
            code: FirebaseFunctionsException.Code,
            provider: HealthProvider,
        ): HealthProviderError = when (code) {
            FirebaseFunctionsException.Code.INVALID_ARGUMENT -> Unsupported(provider = provider)
            FirebaseFunctionsException.Code.FAILED_PRECONDITION -> NotConnected
            FirebaseFunctionsException.Code.DEADLINE_EXCEEDED -> TimedOut(provider = provider)
            FirebaseFunctionsException.Code.INTERNAL,
            FirebaseFunctionsException.Code.UNAVAILABLE,
            FirebaseFunctionsException.Code.RESOURCE_EXHAUSTED,
            FirebaseFunctionsException.Code.ABORTED,
            FirebaseFunctionsException.Code.UNKNOWN,
            -> Unreachable(provider = provider)
            else -> Generic
        }
    }
}
