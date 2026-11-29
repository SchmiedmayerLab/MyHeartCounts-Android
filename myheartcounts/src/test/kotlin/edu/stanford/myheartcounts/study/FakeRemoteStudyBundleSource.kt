//
// This source file is part of the My Heart Counts Android open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package edu.stanford.myheartcounts.study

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

    /**
     * How often a bundle was loaded.
     */
    var loads = 0
        private set

    override val isAvailable: StateFlow<Boolean> = available

    override suspend fun load(archiveName: String): Result<StudyBundle> {
        loads += 1
        return result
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
