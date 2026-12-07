//
// This source file is part of the My Heart Counts Android open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package edu.stanford.myheartcounts.timedtest

import com.google.firebase.firestore.QuerySnapshot
import edu.stanford.myheartcounts.firebase.MHCFirestore
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import org.grovealliance.account.Account
import org.grovealliance.account.accountId

/**
 * The signed-in participant's [TimedTestResult]s, as they change.
 */
interface TimedTestResultSource {

    /**
     * The participant's results, newest first, each time they change. Results stored on this device
     * are included before they are uploaded.
     *
     * Follows the signed-in account, starting over when it changes and staying silent while nobody
     * is signed in. Observations that cannot be read are left out. A failed read is emitted as such
     * and stops following the results until the account changes.
     */
    fun results(): Flow<Result<List<TimedTestResult>>>
}

/**
 * Default [TimedTestResultSource] implementation, reading the collection the results are uploaded to.
 */
class TimedTestResultSourceImpl(
    private val account: Account,
    private val firestore: MHCFirestore,
    private val decoder: TimedTestResultDecoder,
    private val processingDispatcher: CoroutineDispatcher,
) : TimedTestResultSource {

    @OptIn(ExperimentalCoroutinesApi::class)
    override fun results(): Flow<Result<List<TimedTestResult>>> = account.details
        .map { it?.accountId }
        .distinctUntilChanged()
        .flatMapLatest { accountId ->
            if (accountId == null) {
                emptyFlow()
            } else {
                snapshots()
                    .map { result -> result.map { results(snapshot = it) } }
                    .flowOn(processingDispatcher)
            }
        }

    /**
     * The collection's snapshots as its documents change. A failed listener emits its error and
     * ends the flow.
     */
    private fun snapshots(): Flow<Result<QuerySnapshot>> = callbackFlow {
        val registration = firestore.healthObservations(sampleTypeIdentifier = TimedTestCoding.SAMPLE_TYPE)
            .addSnapshotListener { snapshot, error ->
                when {
                    error != null -> {
                        trySend(Result.failure(error))
                        close()
                    }
                    snapshot != null -> trySend(Result.success(snapshot))
                }
            }
        awaitClose { registration.remove() }
    }.conflate()

    private fun results(snapshot: QuerySnapshot): List<TimedTestResult> = snapshot.documents
        .mapNotNull { decoder.decode(data = it.data.orEmpty()) }
        .sortedByDescending { it.start }
}
