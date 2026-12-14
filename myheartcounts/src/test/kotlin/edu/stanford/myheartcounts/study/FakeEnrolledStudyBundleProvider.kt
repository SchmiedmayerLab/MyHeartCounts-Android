//
// This source file is part of the My Heart Counts Android open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package edu.stanford.myheartcounts.study

import org.grovealliance.studydefinition.FileReference
import org.grovealliance.studydefinition.StudyBundle
import java.io.File
import java.util.Locale
import java.util.UUID

class FakeEnrolledStudyBundleProvider : EnrolledStudyBundleProvider {
    private var bundle: Result<StudyBundle> = Result.failure(IllegalStateException("No study bundle"))
    private var contentLocale: Locale = Locale.US

    /**
     * The enrollment id of every [get] and [resolve] call, in order.
     */
    val requestedEnrollmentIds = mutableListOf<UUID?>()

    override suspend fun get(enrollmentId: UUID?): Result<StudyBundle> {
        requestedEnrollmentIds.add(enrollmentId)
        return bundle
    }

    override suspend fun resolve(fileRef: FileReference, enrollmentId: UUID?): Result<String?> =
        get(enrollmentId = enrollmentId).mapCatching {
            it.resolve(fileRef = fileRef, locale = contentLocale)?.takeIf(File::exists)?.readText()
        }

    /**
     * Sets the bundle [get] serves.
     */
    fun setBundle(bundle: Result<StudyBundle>) {
        this.bundle = bundle
    }

    /**
     * Sets the locale [resolve] resolves files in.
     */
    fun setContentLocale(locale: Locale) {
        contentLocale = locale
    }
}
