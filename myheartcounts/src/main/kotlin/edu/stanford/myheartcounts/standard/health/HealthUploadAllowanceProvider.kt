//
// This source file is part of the My Heart Counts Android open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package edu.stanford.myheartcounts.standard.health

import org.grovealliance.core.foundation.TimeProvider
import org.grovealliance.storage.local.KeyValueStorage
import kotlin.time.Duration
import kotlin.time.Duration.Companion.days

/**
 * Decides how much staged health data a background run may upload, so that uploading spends the
 * battery only while charging, or sparingly once the backlog has waited too long.
 */
interface HealthUploadAllowanceProvider {

    /**
     * How much the next run may upload.
     */
    fun allowance(): HealthUploadAllowance

    /**
     * Records that everything due was uploaded.
     */
    fun recordCompleteUpload()
}

/**
 * How much staged health data a background run may upload.
 */
enum class HealthUploadAllowance {
    /**
     * Nothing; the data waits for a later run.
     */
    None,

    /**
     * A single archive of samples and one of deletions, to make progress on a stale backlog.
     */
    Limited,

    /**
     * Everything due.
     */
    Full,
}

/**
 * Default [HealthUploadAllowanceProvider] implementation.
 *
 * Battery saver allows nothing and charging allows everything. On battery, a backlog whose last
 * complete upload is more than a day old may make limited progress; until a first complete upload,
 * the first time the allowance was asked for stands in for it, so a fresh install does not count
 * as stale.
 */
class HealthUploadAllowanceProviderImpl(
    private val storage: KeyValueStorage,
    private val timeProvider: TimeProvider,
    private val powerState: DevicePowerState,
) : HealthUploadAllowanceProvider {

    override fun allowance(): HealthUploadAllowance {
        val now = timeProvider.currentTimeMillis()
        val lastUpload = storedMillis(key = KEY_LAST_COMPLETE_UPLOAD)
            ?: storedMillis(key = KEY_BASELINE)
            ?: now.also { storage.putLong(key = KEY_BASELINE, value = it) }
        return when {
            powerState.isPowerSaveMode() -> HealthUploadAllowance.None
            powerState.isCharging() -> HealthUploadAllowance.Full
            now - lastUpload > STALENESS.inWholeMilliseconds -> HealthUploadAllowance.Limited
            else -> HealthUploadAllowance.None
        }
    }

    override fun recordCompleteUpload() {
        storage.putLong(key = KEY_LAST_COMPLETE_UPLOAD, value = timeProvider.currentTimeMillis())
    }

    private fun storedMillis(key: String): Long? =
        storage.getLong(key = key, default = NO_TIME).takeIf { it != NO_TIME }

    private companion object {
        const val KEY_LAST_COMPLETE_UPLOAD = "health_upload_last_complete"
        const val KEY_BASELINE = "health_upload_allowance_baseline"
        const val NO_TIME = -1L
        val STALENESS: Duration = 1.days
    }
}
