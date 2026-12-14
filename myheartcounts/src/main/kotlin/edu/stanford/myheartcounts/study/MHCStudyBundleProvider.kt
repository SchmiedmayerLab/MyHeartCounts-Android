//
// This source file is part of the My Heart Counts Android open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package edu.stanford.myheartcounts.study

import org.grovealliance.core.Module
import org.grovealliance.core.foundation.LocaleProvider
import org.grovealliance.studydefinition.FileReference
import org.grovealliance.studydefinition.StudyBundle

/**
 * Provides the study bundle describing the study a participant takes part in, in the edition of
 * their [StudyVariantProvider.currentVariant].
 *
 * The bundle is loaded when the app is configured, and again whenever the variant changes or a
 * backend becomes available, and handed
 * to the study manager, which carries an existing enrollment forward when the bundle describes a
 * newer revision of the study. This never creates an enrollment; that happens once, when the
 * participant completes onboarding.
 */
interface MHCStudyBundleProvider : Module {

    /**
     * The current variant's study bundle, loaded on first use and kept for later calls until the
     * variant changes or a backend becomes available.
     *
     * Concurrent calls share a single load; a failed load is not remembered, so a later call
     * attempts it again. A load for a variant or backend that is no longer current is cancelled,
     * failing its callers with [StudyBundleLoadException.UnableToFetch].
     */
    suspend fun get(): Result<StudyBundle>

    /**
     * The text of the file [fileRef] refers to in the current variant's study bundle, localized for
     * the [LocaleProvider.getCurrentLocale], or null when the bundle has no such file.
     */
    suspend fun resolve(fileRef: FileReference): Result<String?>

    /**
     * Downloads the current variant's bundle published on the study's backend and, when it
     * describes another revision than the bundle in use, makes it current and hands it to the study
     * manager. Keeps the bundle in use when the download fails, failing with a
     * [StudyBundleLoadException].
     */
    suspend fun refresh(): Result<StudyBundle>
}
