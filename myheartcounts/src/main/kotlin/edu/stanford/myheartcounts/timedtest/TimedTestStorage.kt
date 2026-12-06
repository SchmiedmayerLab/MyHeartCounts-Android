//
// This source file is part of the My Heart Counts Android open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package edu.stanford.myheartcounts.timedtest

import org.grovealliance.foundation.JsonSerializer
import org.grovealliance.storage.local.KeyValueStorage

/**
 * Keeps the timed test in progress, so it survives the app being closed.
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
}

/**
 * [TimedTestStorage] persisted in the app's [KeyValueStorage].
 */
class TimedTestStorageImpl(
    private val storage: KeyValueStorage,
) : TimedTestStorage {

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

    private companion object {
        const val KEY_ACTIVE_TEST = "active_timed_test"
    }
}
