//
// This source file is part of the My Heart Counts Android open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package edu.stanford.myheartcounts.study

import kotlinx.coroutines.flow.StateFlow
import org.grovealliance.core.Module
import org.grovealliance.core.foundation.LocaleProvider
import org.grovealliance.studydefinition.FileReference
import org.grovealliance.studydefinition.StudyBundle

/**
 * Provides the study bundle describing the study a participant takes part in, in the edition of
 * their [StudyVariantProvider.currentVariant].
 *
 * The bundle is loaded when the app is configured, and again whenever the variant changes, and handed
 * to the study manager, which carries an existing enrollment forward when the bundle describes a
 * newer revision of the study. This never creates an enrollment; that happens once, when the
 * participant completes onboarding.
 */
interface MHCStudyBundleProvider : Module {

    /**
     * The current variant's study bundle as last loaded or refreshed, or null while none is loaded.
     * Emits again whenever a load or refresh stores a bundle, and when the variant changes.
     */
    val bundle: StateFlow<StudyBundle?>

    /**
     * The current value of [bundle].
     */
    val currentBundle: StudyBundle?

    /**
     * The current variant's study bundle, loaded on first use and kept for later calls, separately
     * for each variant.
     *
     * Concurrent calls share a single load; a failed load is not remembered, so a later call
     * attempts it again.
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
