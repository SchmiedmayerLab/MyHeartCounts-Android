//
// This source file is part of the My Heart Counts Android open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package edu.stanford.myheartcounts.study

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import org.grovealliance.core.coroutines.runCatchingAsync
import org.grovealliance.core.foundation.LocaleProvider
import org.grovealliance.core.logging.groveLogger
import org.grovealliance.study.StudyManager
import org.grovealliance.studydefinition.FileReference
import org.grovealliance.studydefinition.StudyBundle
import java.io.File
import java.util.UUID

/**
 * Provides the study bundle an enrolled participant's study content is read from: the bundle stored
 * with their enrollment, which is available at once and describes the revision they take part in.
 *
 * Without an enrollment, or when the enrollment's bundle cannot be opened, it serves the bundle of
 * [MHCStudyBundleProvider] instead.
 */
interface EnrolledStudyBundleProvider {

    /**
     * The bundle stored with the enrollment with [enrollmentId], or with the participant's first
     * enrollment when [enrollmentId] is null.
     */
    suspend fun get(enrollmentId: UUID? = null): Result<StudyBundle>

    /**
     * The text of the file [fileRef] refers to in the bundle [get] serves for [enrollmentId],
     * localized for the [LocaleProvider.getCurrentLocale], or null when the bundle has no such file.
     */
    suspend fun resolve(fileRef: FileReference, enrollmentId: UUID? = null): Result<String?>
}

/**
 * Default [EnrolledStudyBundleProvider] implementation, reading the enrollment's bundle from the
 * [studyManager] and falling back to the [studyBundleProvider].
 */
class EnrolledStudyBundleProviderImpl(
    private val studyManager: StudyManager,
    private val studyBundleProvider: MHCStudyBundleProvider,
    private val localeProvider: LocaleProvider,
    private val ioDispatcher: CoroutineDispatcher,
) : EnrolledStudyBundleProvider {
    private val logger by groveLogger()

    override suspend fun get(enrollmentId: UUID?): Result<StudyBundle> {
        val enrollment = runCatchingAsync {
            when (enrollmentId) {
                null -> studyManager.studyEnrollments().firstOrNull()
                else -> studyManager.enrollment(id = enrollmentId)
            }
        }.getOrNull() ?: return studyBundleProvider.get()
        val bundle = studyManager.studyBundle(enrollment = enrollment)
        if (bundle == null) logger.w { "The enrollment's study bundle is unavailable; using the study bundle provider's." }
        return bundle?.let { Result.success(it) } ?: studyBundleProvider.get()
    }

    override suspend fun resolve(fileRef: FileReference, enrollmentId: UUID?): Result<String?> =
        get(enrollmentId = enrollmentId).fold(
            onSuccess = { bundle ->
                runCatchingAsync {
                    withContext(ioDispatcher) {
                        bundle.resolve(fileRef = fileRef, locale = localeProvider.getCurrentLocale())
                            ?.takeIf(File::exists)
                            ?.readText()
                    }
                }
            },
            onFailure = { Result.failure(it) },
        )
}
