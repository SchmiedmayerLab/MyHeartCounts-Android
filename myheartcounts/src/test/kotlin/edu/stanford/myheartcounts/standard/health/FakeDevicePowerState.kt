//
// This source file is part of the My Heart Counts Android open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package edu.stanford.myheartcounts.standard.health

/**
 * A [DevicePowerState] reporting what [setCharging] and [setPowerSaveMode] set; on battery with
 * battery saver off by default.
 */
class FakeDevicePowerState : DevicePowerState {
    private var isCharging = false
    private var isPowerSaveMode = false

    /**
     * Sets whether the device reports being connected to power.
     */
    fun setCharging(charging: Boolean) {
        isCharging = charging
    }

    /**
     * Sets whether the device reports battery saver as on.
     */
    fun setPowerSaveMode(enabled: Boolean) {
        isPowerSaveMode = enabled
    }

    override fun isCharging(): Boolean = isCharging

    override fun isPowerSaveMode(): Boolean = isPowerSaveMode
}
