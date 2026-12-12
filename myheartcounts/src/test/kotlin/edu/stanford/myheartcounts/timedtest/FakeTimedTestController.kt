//
// This source file is part of the My Heart Counts Android open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package edu.stanford.myheartcounts.timedtest

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import org.grovealliance.studydefinition.TimedWalkingTestConfiguration

/**
 * A [TimedTestController] whose state is set by the test and that records the tests it is asked to
 * start, succeeding until [setStartResult] says otherwise.
 */
class FakeTimedTestController : TimedTestController {
    private val mutableState = MutableStateFlow<TimedTestState>(TimedTestState.Idle)
    private val recordedStarts = mutableListOf<TimedTestRequest>()
    private var startResult: Result<Unit> = Result.success(Unit)

    override val state: StateFlow<TimedTestState> = mutableState

    override val currentState: TimedTestState get() = mutableState.value

    override var missingDistancePermissions: List<String> = emptyList()
        private set

    /**
     * Sets the permissions that would let a test measure its distance more precisely.
     */
    fun setMissingDistancePermissions(permissions: List<String>) {
        missingDistancePermissions = permissions
    }

    /**
     * Every test asked to start, in order.
     */
    val starts: List<TimedTestRequest> get() = recordedStarts

    /**
     * How often a test was discarded.
     */
    var discards = 0
        private set

    /**
     * Sets the controller's state.
     */
    fun setState(state: TimedTestState) {
        mutableState.value = state
    }

    /**
     * Sets what starting a test returns.
     */
    fun setStartResult(result: Result<Unit>) {
        startResult = result
    }

    override fun start(test: TimedWalkingTestConfiguration, completion: TimedTestCompletion): Result<Unit> {
        recordedStarts += TimedTestRequest(
            test = test,
            completion = completion,
        )
        return startResult
    }

    /**
     * How often how a test ended was dismissed.
     */
    var dismisses = 0
        private set

    override fun dismiss() {
        dismisses += 1
        mutableState.value = when (val state = mutableState.value) {
            is TimedTestState.Finished, is TimedTestState.Interrupted -> TimedTestState.Idle
            else -> state
        }
    }

    override suspend fun discard() {
        discards += 1
    }
}
