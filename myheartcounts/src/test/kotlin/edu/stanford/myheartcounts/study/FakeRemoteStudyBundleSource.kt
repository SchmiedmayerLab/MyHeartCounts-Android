//
// This source file is part of the My Heart Counts Android open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package edu.stanford.myheartcounts.study

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import org.grovealliance.studydefinition.StudyBundle

/**
 * A [RemoteStudyBundleSource] without a backend until [setAvailable], loading the result set
 * through [setResult] and counting its loads in [loads].
 */
class FakeRemoteStudyBundleSource : RemoteStudyBundleSource {
    private val available = MutableStateFlow(false)
    private var result: Result<StudyBundle> = Result.failure(StudyBundleLoadException.NoBackend())
    private val stalled = mutableMapOf<String, CompletableDeferred<Result<StudyBundle>>>()

    /**
     * How often a bundle was loaded.
     */
    var loads = 0
        private set

    /**
     * How many loads were cancelled before they finished.
     */
    var cancellations = 0
        private set

    override val isAvailable: StateFlow<Boolean> = available

    override suspend fun load(archiveName: String): Result<StudyBundle> {
        loads += 1
        val stall = stalled[archiveName] ?: return result
        return try {
            stall.await()
        } catch (cancellation: CancellationException) {
            cancellations += 1
            throw cancellation
        }
    }

    /**
     * Makes loads of [archiveName] wait until [release] is called for it, or they are cancelled.
     */
    fun stall(archiveName: String) {
        stalled[archiveName] = CompletableDeferred()
    }

    /**
     * Finishes the waiting loads of [archiveName] with the result set by [setResult], and lets later
     * loads of it finish at once.
     */
    fun release(archiveName: String) {
        stalled.remove(archiveName)?.complete(result)
    }

    /**
     * Sets whether a backend is configured.
     */
    fun setAvailable(isAvailable: Boolean) {
        available.value = isAvailable
    }

    /**
     * Sets the result [load] returns.
     */
    fun setResult(result: Result<StudyBundle>) {
        this.result = result
    }
}
