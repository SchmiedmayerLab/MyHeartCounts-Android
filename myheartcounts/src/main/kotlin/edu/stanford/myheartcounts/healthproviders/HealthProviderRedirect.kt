//
// This source file is part of the My Heart Counts Android open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package edu.stanford.myheartcounts.healthproviders

import java.net.URI
import java.net.URISyntaxException
import java.net.URLDecoder

/**
 * Where the backend sends the participant back to once a provider's authorization ended.
 */
sealed interface HealthProviderRedirect {

    /**
     * [provider] was connected.
     */
    data class Connected(val provider: HealthProvider) : HealthProviderRedirect

    /**
     * The connection failed for [reason]. [provider] is `null` if the backend couldn't tell which
     * one it was, such as for an unknown or expired authorization request.
     */
    data class Failed(
        val provider: HealthProvider?,
        val reason: Reason,
    ) : HealthProviderRedirect

    /**
     * Why a connection attempt failed.
     */
    sealed interface Reason {

        /**
         * A value suitable for logging.
         */
        val logValue: String

        /**
         * Whether the failure is shown to the participant. Denying access is not an error.
         */
        val isUserVisible: Boolean get() = this != AccessDenied

        /**
         * The participant denied access or cancelled on the provider's consent page.
         */
        data object AccessDenied : Reason {
            override val logValue = "access_denied"
        }

        /**
         * The callback was malformed.
         */
        data object InvalidRequest : Reason {
            override val logValue = "invalid_request"
        }

        /**
         * The authorization request was unknown or already used.
         */
        data object InvalidState : Reason {
            override val logValue = "invalid_state"
        }

        /**
         * The authorization request was older than the backend accepts.
         */
        data object StateExpired : Reason {
            override val logValue = "state_expired"
        }

        /**
         * The provider rejected the code exchange.
         */
        data object TokenExchangeFailed : Reason {
            override val logValue = "token_exchange_failed"
        }

        /**
         * The backend couldn't store the connection.
         */
        data object StorageFailed : Reason {
            override val logValue = "storage_failed"
        }

        /**
         * Any other backend failure; also used for missing and unknown reasons.
         */
        data object ConnectionFailed : Reason {
            override val logValue = "connection_failed"
        }

        /**
         * Any other reason, typically an OAuth error of the provider passed through verbatim, such
         * as `invalid_scope`.
         */
        data class ProviderError(val value: String) : Reason {
            override val logValue = value
        }

        companion object {
            fun from(rawValue: String?): Reason = when (rawValue) {
                "access_denied" -> AccessDenied
                "invalid_request" -> InvalidRequest
                "invalid_state" -> InvalidState
                "state_expired" -> StateExpired
                "token_exchange_failed" -> TokenExchangeFailed
                "storage_failed" -> StorageFailed
                null, "", "connection_failed" -> ConnectionFailed
                else -> ProviderError(value = rawValue)
            }
        }
    }

    companion object {

        /**
         * The URL scheme the backend redirects to.
         */
        const val CALLBACK_SCHEME = "myheartcounts"

        /**
         * The URL host the backend redirects to.
         */
        const val CALLBACK_HOST = "health-providers"

        /**
         * Parses the backend's redirect [url], or returns `null` if it isn't one.
         *
         * Supported shapes:
         * - `myheartcounts://health-providers/{provider}/connected`
         * - `myheartcounts://health-providers/{provider}/error?reason={reason}`
         * - `myheartcounts://health-providers/error?reason={reason}`
         *
         * A successful connection to a provider this version of the app doesn't know is not one.
         */
        @Suppress("detekt:ReturnCount")
        fun parse(url: String): HealthProviderRedirect? {
            val uri = try {
                URI(url)
            } catch (_: URISyntaxException) {
                return null
            }
            if (!uri.scheme.equals(CALLBACK_SCHEME, ignoreCase = true)) return null
            if (!uri.host.equals(CALLBACK_HOST, ignoreCase = true)) return null
            val components = uri.path.orEmpty().split("/").filter { it.isNotEmpty() }
            val reason = Reason.from(rawValue = queryParameter(query = uri.rawQuery, name = "reason"))
            return when {
                components.size == 1 && components[0] == "error" -> Failed(provider = null, reason = reason)
                components.size == 2 -> {
                    val provider = HealthProvider.fromId(id = components[0])
                    when (components[1]) {
                        "connected" -> provider?.let(::Connected)
                        "error" -> Failed(provider = provider, reason = reason)
                        else -> null
                    }
                }
                else -> null
            }
        }

        private fun queryParameter(query: String?, name: String): String? = query
            ?.split("&")
            ?.map { it.split("=", limit = 2) }
            ?.firstOrNull { it.first() == name }
            ?.let { URLDecoder.decode(it.getOrElse(1) { "" }, "UTF-8") }
    }
}
