//
// This source file is part of the My Heart Counts Android open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package edu.stanford.myheartcounts.timedtest

import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat
import org.grovealliance.core.lifecycle.AppLifecycle

/**
 * Keeps the app running during a timed test.
 */
interface TimedTestForeground {

    /**
     * Suspends until the app is open, as [startService] may only be called then.
     */
    suspend fun awaitForeground()

    /**
     * Starts the service that keeps the app running until the test is over.
     */
    fun startService(): Result<Unit>
}

/**
 * [TimedTestForeground] starting the [TimedTestService].
 */
class TimedTestForegroundImpl(
    private val context: Context,
    private val appLifecycle: AppLifecycle,
) : TimedTestForeground {

    override suspend fun awaitForeground() = appLifecycle.awaitForeground()

    override fun startService(): Result<Unit> = runCatching {
        ContextCompat.startForegroundService(context, Intent(context, TimedTestService::class.java))
    }
}
