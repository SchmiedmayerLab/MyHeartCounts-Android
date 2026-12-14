//
// This source file is part of the My Heart Counts Android open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package edu.stanford.myheartcounts.study

/**
 * Where the study bundle is taken from.
 */
sealed interface StudyBundleOrigin {

    /**
     * The bundle published on the study's backend, or the packaged one while it cannot be loaded.
     */
    data object Published : StudyBundleOrigin

    /**
     * The bundle packaged with the app, never a published one.
     */
    data object Packaged : StudyBundleOrigin

    /**
     * The bundle archive at [location]: an `http` or `https` URL, or an absolute file path.
     */
    data class Archive(val location: String) : StudyBundleOrigin
}
