//
// This source file is part of the My Heart Counts Android open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package edu.stanford.myheartcounts.timedtest

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.SystemClock
import android.provider.Settings
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import org.grovealliance.core.foundation.TimeProvider
import java.time.Instant

/**
 * The device's step counter. Reading it needs the activity recognition permission.
 */
interface StepCounter {

    /**
     * Whether the device has a step counter.
     */
    val isAvailable: Boolean

    /**
     * Identifies the period the counter has been counting in. It changes when the counter starts
     * over, after which its totals cannot be compared with earlier ones.
     */
    val session: Int

    /**
     * The counter's totals as they change, starting with the current one.
     */
    val readings: Flow<StepReading>
}

/**
 * The number of steps counted since the counter started over, as of [measuredAt].
 */
data class StepReading(
    val total: Long,
    val measuredAt: Instant,
)

/**
 * [StepCounter] backed by the device's step counter sensor, which starts over when the device does.
 */
class StepCounterImpl(
    private val context: Context,
    private val timeProvider: TimeProvider,
) : StepCounter {
    private val sensorManager by lazy { context.getSystemService(SensorManager::class.java) }
    private val sensor: Sensor? get() = sensorManager.getDefaultSensor(Sensor.TYPE_STEP_COUNTER)

    override val isAvailable: Boolean get() = sensor != null

    override val session: Int
        get() = Settings.Global.getInt(context.contentResolver, Settings.Global.BOOT_COUNT, 0)

    override val readings: Flow<StepReading> = callbackFlow {
        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                val age = SystemClock.elapsedRealtimeNanos() - event.timestamp
                trySend(
                    StepReading(
                        total = event.values.first().toLong(),
                        measuredAt = timeProvider.nowInstant().minusNanos(age),
                    ),
                )
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
        }
        sensor?.let { sensorManager.registerListener(listener, it, SensorManager.SENSOR_DELAY_FASTEST) }
        awaitClose { sensorManager.unregisterListener(listener) }
    }
}
