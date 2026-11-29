//
// This source file is part of the My Heart Counts Android open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package edu.stanford.myheartcounts.study

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import org.grovealliance.core.Module
import org.grovealliance.core.requireDependency
import java.util.concurrent.TimeUnit

/**
 * Keeps the study bundle current by refreshing it in background work every few hours, from the
 * moment it is configured.
 */
interface StudyBundleRefreshScheduler : Module

/**
 * Default [StudyBundleRefreshScheduler] implementation, scheduling [StudyBundleRefreshWorker].
 */
class StudyBundleRefreshSchedulerImpl(
    private val context: Context,
) : StudyBundleRefreshScheduler {

    override fun configure() {
        val request = PeriodicWorkRequestBuilder<StudyBundleRefreshWorker>(
            repeatInterval = REFRESH_HOURS,
            repeatIntervalTimeUnit = TimeUnit.HOURS,
        ).setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build()).build()
        WorkManager.getInstance(context).enqueueUniquePeriodicWork(WORK_NAME, ExistingPeriodicWorkPolicy.UPDATE, request)
    }

    private companion object {
        const val REFRESH_HOURS = 12L
        const val WORK_NAME = "mhc-study-bundle-refresh"
    }
}

/**
 * Refreshes the study bundle in scheduled background work, trying again later when the download
 * fails.
 */
class StudyBundleRefreshWorker(
    context: Context,
    parameters: WorkerParameters,
) : CoroutineWorker(
    context,
    parameters,
) {
    override suspend fun doWork(): Result {
        val refreshed = requireDependency<MHCStudyBundleProvider>().refresh()
        return when {
            refreshed.isSuccess || refreshed.exceptionOrNull() is StudyBundleLoadException.NoBackend -> Result.success()
            else -> Result.retry()
        }
    }
}
