//
// This source file is part of the My Heart Counts Android open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package edu.stanford.myheartcounts.healthproviders

import com.google.firebase.functions.FirebaseFunctions
import com.google.firebase.functions.FirebaseFunctionsException
import edu.stanford.myheartcounts.firebase.FirebaseSchema
import edu.stanford.myheartcounts.firebase.MHCFirebaseError
import edu.stanford.myheartcounts.firebase.MHCFirestore
import edu.stanford.myheartcounts.firebase.mhcFirebaseLogger
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.tasks.await
import java.util.concurrent.TimeUnit
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes

/**
 * The backend's callables for connecting, syncing and disconnecting providers on behalf of the
 * signed-in participant. Each throws a [HealthProviderError] when it fails.
 */
interface HealthProviderFunctions {

    /**
     * The URL at which the participant authorizes the backend to read [provider]'s data.
     */
    suspend fun authorizationUrl(provider: HealthProvider): String

    /**
     * Stops importing [provider]'s data. Data already imported is kept.
     */
    suspend fun disconnect(provider: HealthProvider)

    /**
     * Syncs [provider]'s data right away, returning once the backend has.
     */
    suspend fun sync(provider: HealthProvider): HealthProviderSyncResult
}

/**
 * The outcome of a manual sync request.
 */
enum class HealthProviderSyncResult {

    /**
     * The backend synced; the outcome is reflected in the connection document.
     */
    Started,

    /**
     * The backend synced recently, so it didn't sync again.
     */
    Throttled,
}

/**
 * Default [HealthProviderFunctions] implementation, calling the Firebase callables.
 */
class HealthProviderFunctionsImpl(
    private val firestore: MHCFirestore,
) : HealthProviderFunctions {

    private val logger by mhcFirebaseLogger()

    override suspend fun authorizationUrl(provider: HealthProvider): String {
        val response = call(name = FirebaseSchema.Function.GET_HEALTH_PROVIDER_AUTH_URL, provider = provider)
        return response[FirebaseSchema.Function.RESULT_AUTHORIZATION_URL] as? String
            ?: run {
                logger.e { "The authorization URL response was invalid." }
                throw HealthProviderError.Unreachable(provider = provider)
            }
    }

    override suspend fun disconnect(provider: HealthProvider) {
        call(name = FirebaseSchema.Function.DISCONNECT_HEALTH_PROVIDER, provider = provider)
    }

    override suspend fun sync(provider: HealthProvider): HealthProviderSyncResult {
        val response = call(
            name = FirebaseSchema.Function.SYNC_HEALTH_PROVIDER,
            provider = provider,
            timeout = SYNC_TIMEOUT,
        )
        return if (response[FirebaseSchema.Function.RESULT_STATUS] == STATUS_THROTTLED) {
            HealthProviderSyncResult.Throttled
        } else {
            HealthProviderSyncResult.Started
        }
    }

    @Suppress("detekt:TooGenericExceptionCaught")
    private suspend fun call(
        name: String,
        provider: HealthProvider,
        timeout: Duration? = null,
    ): Map<*, *> {
        val accountId = accountId(name = name)
        val callable = FirebaseFunctions.getInstance().getHttpsCallable(name)
        timeout?.let { callable.setTimeout(it.inWholeSeconds, TimeUnit.SECONDS) }
        return try {
            callable.call(
                mapOf(
                    FirebaseSchema.Function.PARAMETER_USER_ID to accountId,
                    FirebaseSchema.Function.PARAMETER_PROVIDER to provider.id,
                ),
            ).await().getData() as? Map<*, *> ?: emptyMap<String, Any>()
        } catch (error: Exception) {
            throw when (error) {
                is CancellationException -> error
                is FirebaseFunctionsException -> HealthProviderError.from(code = error.code, provider = provider)
                    .also { logger.e(error) { "'$name' failed for ${provider.id} with code ${error.code}." } }
                else -> HealthProviderError.Unreachable(provider = provider)
                    .also { logger.e(error) { "'$name' failed for ${provider.id}." } }
            }
        }
    }

    private suspend fun accountId(name: String): String = try {
        firestore.accountId()
    } catch (error: MHCFirebaseError.NotSignedIn) {
        logger.e(error) { "'$name' was called without a signed-in account." }
        throw HealthProviderError.Generic
    }

    private companion object {
        /**
         * The backend syncs before it returns, and may take up to five minutes.
         */
        val SYNC_TIMEOUT = 5.minutes
        const val STATUS_THROTTLED = "throttled"
    }
}
