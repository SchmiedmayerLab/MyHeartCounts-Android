//
// This source file is part of the My Heart Counts Android open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package edu.stanford.myheartcounts.study

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import java.io.File

/**
 * A [StudyBundleArchiveSource] with a backend, copying the archive set through [setArchive] or
 * failing with the error set through [setFailure], and never finishing once [setStalls] is set.
 * Counts its downloads in [downloads] and the cancelled ones in [cancellations].
 */
class FakeStudyBundleArchiveSource : StudyBundleArchiveSource {
    private val available = MutableStateFlow(true)
    private var archive: File? = null
    private var failure: Throwable? = null
    private var stalls = false

    /**
     * How often an archive was downloaded.
     */
    var downloads = 0
        private set

    /**
     * How many downloads were cancelled before they finished.
     */
    var cancellations = 0
        private set

    override val isAvailable: StateFlow<Boolean> = available

    override suspend fun download(archiveName: String, destination: File): Result<Unit> {
        downloads += 1
        if (stalls) {
            try {
                awaitCancellation()
            } catch (cancellation: CancellationException) {
                cancellations += 1
                throw cancellation
            }
        }
        failure?.let { return Result.failure(it) }
        val source = archive ?: return Result.failure(IllegalStateException("No archive set."))
        source.copyTo(target = destination, overwrite = true)
        return Result.success(Unit)
    }

    /**
     * Sets whether a backend is configured.
     */
    fun setAvailable(isAvailable: Boolean) {
        available.value = isAvailable
    }

    /**
     * Sets the archive a download copies.
     */
    fun setArchive(archive: File) {
        this.archive = archive
    }

    /**
     * Sets the error a download fails with.
     */
    fun setFailure(failure: Throwable) {
        this.failure = failure
    }

    /**
     * Sets whether a download never finishes until it is cancelled.
     */
    fun setStalls(stalls: Boolean) {
        this.stalls = stalls
    }
}
