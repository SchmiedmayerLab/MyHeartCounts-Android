//
// This source file is part of the My Heart Counts Android open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package edu.stanford.myheartcounts.timedtest

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.transformWhile

/**
 * [TimedTestResultSource] emitting what is set through [setResults] to everyone following it,
 * starting with the latest. Like the real source, a failure ends the flow it is emitted to.
 */
class FakeTimedTestResultSource : TimedTestResultSource {
    private val results = MutableSharedFlow<Result<List<TimedTestResult>>>(replay = 1)

    /**
     * How often the results were asked for.
     */
    var reads = 0
        private set

    override fun results(): Flow<Result<List<TimedTestResult>>> {
        reads += 1
        return results.transformWhile {
            emit(it)
            it.isSuccess
        }
    }

    /**
     * Emits [results] to everyone following the results and to everyone starting to.
     */
    fun setResults(results: Result<List<TimedTestResult>>) {
        this.results.tryEmit(results)
    }
}
