//
// This source file is part of the My Heart Counts Android open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package edu.stanford.myheartcounts.study

import org.grovealliance.studydefinition.StudyBundle

/**
 * A [PackagedStudyBundleSource] returning the result set through [setResult], failing until then.
 */
class FakePackagedStudyBundleSource : PackagedStudyBundleSource {
    private var result: Result<StudyBundle> = Result.failure(IllegalStateException("No packaged bundle"))

    override fun load(archiveName: String): Result<StudyBundle> = result

    /**
     * Sets the result [load] returns.
     */
    fun setResult(result: Result<StudyBundle>) {
        this.result = result
    }
}
