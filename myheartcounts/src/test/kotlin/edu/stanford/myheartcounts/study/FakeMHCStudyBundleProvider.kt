//
// This source file is part of the My Heart Counts Android open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package edu.stanford.myheartcounts.study

import kotlinx.coroutines.awaitCancellation
import org.grovealliance.studydefinition.FileReference
import org.grovealliance.studydefinition.StudyBundle
import java.io.File
import java.util.Locale

/**
 * An [MHCStudyBundleProvider] serving the bundle set through [setBundle], failing until then, and
 * resolving files in the locale set through [setContentLocale], United States English until then.
 */
class FakeMHCStudyBundleProvider : MHCStudyBundleProvider {
    private var bundle: Result<StudyBundle> = Result.failure(IllegalStateException("No study bundle"))
    private var contentLocale: Locale = Locale.US
    private var isStalled = false

    override suspend fun get(): Result<StudyBundle> {
        if (isStalled) awaitCancellation()
        return bundle
    }

    override suspend fun refresh(): Result<StudyBundle> = bundle

    override suspend fun resolve(fileRef: FileReference): Result<String?> = get().mapCatching {
        it.resolve(fileRef = fileRef, locale = contentLocale)?.takeIf(File::exists)?.readText()
    }

    /**
     * Sets the bundle [get] serves.
     */
    fun setBundle(bundle: Result<StudyBundle>) {
        this.bundle = bundle
    }

    /**
     * Makes [get] and [resolve] suspend until they are cancelled, as a load stalled on its download
     * does.
     */
    fun stall() {
        isStalled = true
    }

    /**
     * Sets the locale [resolve] resolves files in.
     */
    fun setContentLocale(locale: Locale) {
        contentLocale = locale
    }
}
