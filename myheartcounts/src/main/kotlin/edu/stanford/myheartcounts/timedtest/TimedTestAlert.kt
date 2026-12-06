//
// This source file is part of the My Heart Counts Android open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package edu.stanford.myheartcounts.timedtest

import android.content.Context
import android.media.AudioAttributes
import android.os.VibrationEffect
import android.os.Vibrator

/**
 * Tells the participant that a timed test is over.
 */
interface TimedTestAlert {

    /**
     * Signals the end of the test.
     */
    fun signalEnd()
}

/**
 * [TimedTestAlert] that vibrates, also while the screen is off.
 */
class TimedTestAlertImpl(
    private val context: Context,
) : TimedTestAlert {

    @Suppress("DEPRECATION") // The replacements need a newer Android version than the app supports.
    override fun signalEnd() {
        val attributes = AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ALARM).build()
        context.getSystemService(Vibrator::class.java)
            .vibrate(VibrationEffect.createWaveform(PATTERN, NO_REPEAT), attributes)
    }

    private companion object {
        const val PULSES = 5
        const val PULSE_MILLIS = 150L
        const val NO_REPEAT = -1

        // Alternates pauses and pulses, starting with a pause.
        val PATTERN = LongArray(PULSES * 2) { PULSE_MILLIS }
    }
}
