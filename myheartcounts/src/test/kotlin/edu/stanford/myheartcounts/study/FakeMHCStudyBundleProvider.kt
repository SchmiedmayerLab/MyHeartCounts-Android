//
// This source file is part of the My Heart Counts Android open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package edu.stanford.myheartcounts.study

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.grovealliance.studydefinition.FileReference
import org.grovealliance.studydefinition.StudyBundle
import java.io.File
import java.util.Locale

/**
 * An [MHCStudyBundleProvider] serving the bundle set through [setBundle], failing until then, and
 * resolving files in the locale set through [setContentLocale], United States English until then.
 */
class FakeMHCStudyBundleProvider : MHCStudyBundleProvider {
    private var result: Result<StudyBundle> = Result.failure(IllegalStateException("No study bundle"))
    private val _bundle = MutableStateFlow<StudyBundle?>(null)
    private var contentLocale: Locale = Locale.US

    override val bundle: StateFlow<StudyBundle?> = _bundle.asStateFlow()

    override val currentBundle: StudyBundle?
        get() = _bundle.value

    override suspend fun get(): Result<StudyBundle> = result

    override suspend fun refresh(): Result<StudyBundle> = result

    override suspend fun resolve(fileRef: FileReference): Result<String?> = result.mapCatching {
        it.resolve(fileRef = fileRef, locale = contentLocale)?.takeIf(File::exists)?.readText()
    }

    /**
     * Sets the bundle [get] serves, and [bundle] to it when it succeeds.
     */
    fun setBundle(bundle: Result<StudyBundle>) {
        result = bundle
        bundle.onSuccess { _bundle.value = it }
    }

    /**
     * Sets the locale [resolve] resolves files in.
     */
    fun setContentLocale(locale: Locale) {
        contentLocale = locale
    }
}
