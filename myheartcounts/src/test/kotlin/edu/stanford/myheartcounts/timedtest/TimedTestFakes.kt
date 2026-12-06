//
// This source file is part of the My Heart Counts Android open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package edu.stanford.myheartcounts.timedtest

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import org.grovealliance.studydefinition.TimedWalkingTestConfiguration
import java.time.Instant

/**
 * A [StepCounter] whose readings are set by the test, available until [setAvailable] says otherwise.
 */
class FakeStepCounter : StepCounter {
    private val reading = MutableStateFlow<StepReading?>(null)

    override var isAvailable = true
        private set

    override var session = 1
        private set

    override val readings: Flow<StepReading> = reading.filterNotNull()

    /**
     * Sets whether the device has a step counter.
     */
    fun setAvailable(isAvailable: Boolean) {
        this.isAvailable = isAvailable
    }

    /**
     * Sets the period the counter counts in.
     */
    fun setSession(session: Int) {
        this.session = session
    }

    /**
     * Reports [reading] as the counter's latest total.
     */
    fun setReading(reading: StepReading) {
        this.reading.value = reading
    }
}

/**
 * A [LocationTracker] whose positions are reported by the test, available until [setAvailable] says
 * otherwise.
 */
class FakeLocationTracker : LocationTracker {
    private val fix = MutableStateFlow<LocationFix?>(null)

    override var isAvailable = true
        private set

    override val fixes: Flow<LocationFix> = fix.filterNotNull()

    /**
     * Sets whether the device can determine its position.
     */
    fun setAvailable(isAvailable: Boolean) {
        this.isAvailable = isAvailable
    }

    /**
     * Reports [fix] as the device's latest position.
     */
    fun setFix(fix: LocationFix) {
        this.fix.value = fix
    }
}

/**
 * A [TimedTestForeground] that counts service starts, with the app open until [setOpen] says
 * otherwise.
 */
class FakeTimedTestForeground : TimedTestForeground {
    private val isOpen = MutableStateFlow(true)
    private var startResult: Result<Unit> = Result.success(Unit)

    /**
     * How often the service was started.
     */
    var starts = 0
        private set

    /**
     * Sets whether the app is open.
     */
    fun setOpen(isOpen: Boolean) {
        this.isOpen.value = isOpen
    }

    /**
     * Sets what starting the service returns.
     */
    fun setStartResult(result: Result<Unit>) {
        startResult = result
    }

    override suspend fun awaitForeground() {
        isOpen.first { it }
    }

    override fun startService(): Result<Unit> {
        starts += 1
        return startResult
    }
}

/**
 * A [TimedTestAlert] that counts its signals.
 */
class FakeTimedTestAlert : TimedTestAlert {

    /**
     * How often the end was signalled.
     */
    var signals = 0
        private set

    override fun signalEnd() {
        signals += 1
    }
}

/**
 * A [TimedTestTaskCompleter] that records what it is asked to complete. The next matching task is
 * [nextMatchingTask], and completing succeeds until [setResult] says otherwise.
 */
class FakeTimedTestTaskCompleter : TimedTestTaskCompleter {
    private val recordedResolutions = mutableListOf<TimedTestCompletion>()
    private val recordedCompletions = mutableListOf<TimedTestCompletion.ScheduledTask>()
    private var result: Result<Unit> = Result.success(Unit)

    /**
     * The occurrence a test that completes the next matching task resolves to.
     */
    val nextMatchingTask = TimedTestCompletion.ScheduledTask(
        taskId = "timed-test",
        occurrenceStart = Instant.parse("2026-01-01T00:00:00Z"),
    )

    /**
     * Every completion resolved, in order.
     */
    val resolutions: List<TimedTestCompletion> get() = recordedResolutions

    /**
     * Every occurrence asked to be completed, in order.
     */
    val completions: List<TimedTestCompletion.ScheduledTask> get() = recordedCompletions

    /**
     * Sets what completing returns.
     */
    fun setResult(result: Result<Unit>) {
        this.result = result
    }

    override suspend fun resolve(
        test: TimedWalkingTestConfiguration,
        completion: TimedTestCompletion,
    ): TimedTestCompletion.ScheduledTask? {
        recordedResolutions += completion
        return when (completion) {
            is TimedTestCompletion.ScheduledTask -> completion
            TimedTestCompletion.NextMatchingTask -> nextMatchingTask
            TimedTestCompletion.None -> null
        }
    }

    override suspend fun complete(task: TimedTestCompletion.ScheduledTask): Result<Unit> {
        recordedCompletions += task
        return result
    }
}

/**
 * A [TimedTestResultUploader] that records what it is given, succeeding until [setResult] says
 * otherwise.
 */
class FakeTimedTestResultUploader : TimedTestResultUploader {
    private val recorded = mutableListOf<TimedTestResult>()
    private var result: Result<Unit> = Result.success(Unit)
    private val isPaused = MutableStateFlow(false)

    /**
     * Every result uploaded, in order.
     */
    val uploads: List<TimedTestResult> get() = recorded

    /**
     * Sets what uploading returns.
     */
    fun setResult(result: Result<Unit>) {
        this.result = result
    }

    /**
     * Sets whether uploads wait, as without a connection, until this is set back to `false`.
     */
    fun setPaused(isPaused: Boolean) {
        this.isPaused.value = isPaused
    }

    override suspend fun upload(result: TimedTestResult): Result<Unit> {
        isPaused.first { !it }
        recorded += result
        return this.result
    }
}
