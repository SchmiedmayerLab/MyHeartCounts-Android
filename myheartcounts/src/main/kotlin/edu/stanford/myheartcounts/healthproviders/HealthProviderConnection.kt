//
// This source file is part of the My Heart Counts Android open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package edu.stanford.myheartcounts.healthproviders

import java.time.Instant
import java.time.format.DateTimeParseException
import java.util.Date

/**
 * The backend's status document of the participant's connection to [provider], read from
 * `users/{uid}/healthProviderConnections/{provider}`. It holds no tokens.
 *
 * @property scopes The granted OAuth scopes; empty when disconnected.
 * @property lastSyncAt The end of the last successfully synced window; data is complete up to here.
 * @property lastSyncAttemptAt When the backend last tried a sync, regardless of its outcome.
 * @property initialSyncCompletedAt Set once the initial history import has finished.
 */
data class HealthProviderConnection(
    val provider: HealthProvider,
    val status: Status,
    val scopes: List<String> = emptyList(),
    val connectedAt: Instant? = null,
    val lastSyncAt: Instant? = null,
    val lastSyncAttemptAt: Instant? = null,
    val lastSyncStatus: SyncStatus? = null,
    val lastError: SyncError? = null,
    val initialSyncCompletedAt: Instant? = null,
) {

    /**
     * Whether the connection is active.
     */
    val isConnected: Boolean get() = status == Status.Connected

    /**
     * How the connection is presented to the participant.
     */
    val displayState: DisplayState
        get() = when (status) {
            Status.Disconnected, is Status.Unknown -> DisplayState.NotConnected
            Status.Error -> DisplayState.AuthFailed
            // A failed sync is checked before the initial import, since a failed initial import
            // would otherwise show as importing indefinitely.
            Status.Connected -> when {
                lastSyncStatus == SyncStatus.Error -> DisplayState.SyncProblems(error = lastError)
                initialSyncCompletedAt == null -> DisplayState.Importing
                else -> DisplayState.Synced(lastSyncAt = lastSyncAt)
            }
        }

    /**
     * The requested scopes the participant didn't grant, for providers that allow partial grants;
     * empty without scope information, so that no warning is shown then.
     */
    val missingScopes: Set<String>
        get() {
            if (!isConnected || scopes.isEmpty()) return emptySet()
            return provider.requestedScopes.filterTo(mutableSetOf()) { requested ->
                scopes.none { it == requested || it.endsWith("/$requested") }
            }
        }

    /**
     * The connection's status.
     */
    sealed interface Status {
        data object Connected : Status
        data object Disconnected : Status

        /**
         * The provider rejected the backend's credentials; the participant needs to reconnect.
         */
        data object Error : Status

        /**
         * A status this version of the app doesn't know, as [rawValue].
         */
        data class Unknown(val rawValue: String) : Status

        companion object {
            fun from(rawValue: String): Status = when (rawValue) {
                "connected" -> Connected
                "disconnected" -> Disconnected
                "error" -> Error
                else -> Unknown(rawValue = rawValue)
            }
        }
    }

    /**
     * The outcome of the last sync.
     */
    sealed interface SyncStatus {
        data object Ok : SyncStatus
        data object Error : SyncStatus
        data class Unknown(val rawValue: String) : SyncStatus

        companion object {
            fun from(rawValue: String): SyncStatus = when (rawValue) {
                "ok" -> Ok
                "error" -> Error
                else -> Unknown(rawValue = rawValue)
            }
        }
    }

    /**
     * Why the last sync failed.
     */
    sealed interface SyncError {
        data object AuthFailed : SyncError
        data object ProviderUnavailable : SyncError
        data object PartialFailure : SyncError
        data class Unknown(val rawValue: String) : SyncError

        companion object {
            fun from(rawValue: String): SyncError = when (rawValue) {
                "auth_failed" -> AuthFailed
                "provider_unavailable" -> ProviderUnavailable
                "partial_failure" -> PartialFailure
                else -> Unknown(rawValue = rawValue)
            }
        }
    }

    /**
     * How a connection is presented to the participant.
     */
    sealed interface DisplayState {

        /**
         * There is no connection; the participant can connect the provider.
         */
        data object NotConnected : DisplayState

        /**
         * The provider was just connected, and the initial history import is still running.
         */
        data object Importing : DisplayState

        /**
         * The connection is healthy.
         */
        data class Synced(val lastSyncAt: Instant?) : DisplayState

        /**
         * The connection is active, but the last sync failed; the backend retries automatically.
         */
        data class SyncProblems(val error: SyncError?) : DisplayState

        /**
         * The provider rejected the backend's credentials; the participant needs to reconnect.
         */
        data object AuthFailed : DisplayState
    }

    companion object {

        /**
         * The connection the document [data] with the identifier [documentId] describes, or
         * `null` if it belongs to a provider this version of the app doesn't know or has no
         * status.
         *
         * The document identifier is the provider's identifier. Dates may be [Instant]s, [Date]s
         * or ISO 8601 strings; missing, `null` and malformed values are read as absent.
         */
        fun fromDocument(documentId: String, data: Map<String, Any?>): HealthProviderConnection? {
            val provider = HealthProvider.fromId(id = documentId) ?: return null
            val status = (data[FIELD_STATUS] as? String)?.let(Status::from) ?: return null
            return HealthProviderConnection(
                provider = provider,
                status = status,
                scopes = (data[FIELD_SCOPES] as? List<*>)?.filterIsInstance<String>().orEmpty(),
                connectedAt = instant(data[FIELD_CONNECTED_AT]),
                lastSyncAt = instant(data[FIELD_LAST_SYNC_AT]),
                lastSyncAttemptAt = instant(data[FIELD_LAST_SYNC_ATTEMPT_AT]),
                lastSyncStatus = (data[FIELD_LAST_SYNC_STATUS] as? String)?.let(SyncStatus::from),
                lastError = (data[FIELD_LAST_ERROR] as? String)?.let(SyncError::from),
                initialSyncCompletedAt = instant(data[FIELD_INITIAL_SYNC_COMPLETED_AT]),
            )
        }

        private fun instant(value: Any?): Instant? = when (value) {
            is Instant -> value
            is Date -> value.toInstant()
            is String -> try {
                Instant.parse(value)
            } catch (_: DateTimeParseException) {
                null
            }
            else -> null
        }

        private const val FIELD_STATUS = "status"
        private const val FIELD_SCOPES = "scopes"
        private const val FIELD_CONNECTED_AT = "connectedAt"
        private const val FIELD_LAST_SYNC_AT = "lastSyncAt"
        private const val FIELD_LAST_SYNC_ATTEMPT_AT = "lastSyncAttemptAt"
        private const val FIELD_LAST_SYNC_STATUS = "lastSyncStatus"
        private const val FIELD_LAST_ERROR = "lastError"
        private const val FIELD_INITIAL_SYNC_COMPLETED_AT = "initialSyncCompletedAt"
    }
}
