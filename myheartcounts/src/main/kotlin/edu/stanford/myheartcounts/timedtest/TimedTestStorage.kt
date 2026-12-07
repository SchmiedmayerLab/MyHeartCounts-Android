//
// This source file is part of the My Heart Counts Android open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package edu.stanford.myheartcounts.timedtest

import kotlinx.serialization.builtins.ListSerializer
import org.grovealliance.foundation.JsonSerializer
import org.grovealliance.storage.local.KeyValueStorage
import java.util.UUID

/**
 * Keeps the timed test in progress and the results not uploaded yet, so they survive the app being
 * closed.
 */
interface TimedTestStorage {

    /**
     * The saved test, or `null` when there is none.
     */
    fun load(): ActiveTimedTest?

    /**
     * Saves [test] in place of any other.
     */
    fun save(test: ActiveTimedTest)

    /**
     * Forgets the saved test.
     */
    fun clear()

    /**
     * The results waiting to be uploaded, oldest first.
     */
    fun pendingResults(): List<TimedTestResult>

    /**
     * Keeps [result] until it was uploaded, in place of a result with the same id.
     */
    fun addPendingResult(result: TimedTestResult)

    /**
     * Forgets the pending result with [id].
     */
    fun removePendingResult(id: UUID)

    /**
     * Forgets every pending result.
     */
    fun clearPendingResults()
}

/**
 * [TimedTestStorage] persisted in the app's [KeyValueStorage].
 */
class TimedTestStorageImpl(
    private val storage: KeyValueStorage,
) : TimedTestStorage {
    private val resultsSerializer = ListSerializer(TimedTestResult.serializer())

    override fun load(): ActiveTimedTest? = storage.getString(key = KEY_ACTIVE_TEST)
        ?.let { JsonSerializer.decodeOrNull(text = it, deserializer = ActiveTimedTest.serializer()) }

    override fun save(test: ActiveTimedTest) {
        storage.putString(
            key = KEY_ACTIVE_TEST,
            value = JsonSerializer.encode(value = test, strategy = ActiveTimedTest.serializer()),
        )
    }

    override fun clear() {
        storage.delete(key = KEY_ACTIVE_TEST)
    }

    override fun pendingResults(): List<TimedTestResult> = storage.getString(key = KEY_PENDING_RESULTS)
        ?.let { JsonSerializer.decodeOrNull(text = it, deserializer = resultsSerializer) }
        .orEmpty()

    override fun addPendingResult(result: TimedTestResult) {
        savePendingResults(results = pendingResults().filterNot { it.id == result.id } + result)
    }

    override fun removePendingResult(id: UUID) {
        savePendingResults(results = pendingResults().filterNot { it.id == id })
    }

    override fun clearPendingResults() {
        storage.delete(key = KEY_PENDING_RESULTS)
    }

    private fun savePendingResults(results: List<TimedTestResult>) {
        if (results.isEmpty()) {
            clearPendingResults()
        } else {
            storage.putString(
                key = KEY_PENDING_RESULTS,
                value = JsonSerializer.encode(value = results, strategy = resultsSerializer),
            )
        }
    }

    private companion object {
        const val KEY_ACTIVE_TEST = "active_timed_test"
        const val KEY_PENDING_RESULTS = "pending_timed_test_results"
    }
}
