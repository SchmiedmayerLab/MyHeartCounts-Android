//
// This source file is part of the My Heart Counts Android open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package edu.stanford.myheartcounts.standard.health

import android.content.Context
import android.os.BatteryManager
import android.os.PowerManager

/**
 * The device's power situation, which decides how much background work may run.
 */
interface DevicePowerState {

    /**
     * Whether the device is connected to a power source.
     */
    fun isCharging(): Boolean

    /**
     * Whether the participant turned on battery saver.
     */
    fun isPowerSaveMode(): Boolean
}

/**
 * [DevicePowerState] read from the system services, fresh on every call.
 */
class DevicePowerStateImpl(
    private val context: Context,
) : DevicePowerState {

    override fun isCharging(): Boolean =
        context.getSystemService(BatteryManager::class.java)?.isCharging == true

    override fun isPowerSaveMode(): Boolean =
        context.getSystemService(PowerManager::class.java)?.isPowerSaveMode == true
}
