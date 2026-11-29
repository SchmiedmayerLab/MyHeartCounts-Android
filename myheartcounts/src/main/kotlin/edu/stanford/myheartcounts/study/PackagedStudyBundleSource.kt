//
// This source file is part of the My Heart Counts Android open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package edu.stanford.myheartcounts.study

import android.content.Context
import org.grovealliance.studydefinition.StudyBundle
import java.io.File

/**
 * Opens the study bundles packaged with the app.
 */
interface PackagedStudyBundleSource {

    /**
     * Unpacks and opens the packaged bundle archive named [archiveName].
     */
    fun load(archiveName: String): Result<StudyBundle>
}

/**
 * Default [PackagedStudyBundleSource] implementation, unpacking the archive from the app's assets
 * into the cache directory on each load, since a bundle must be read from a directory on disk.
 */
class PackagedStudyBundleSourceImpl(
    private val context: Context,
) : PackagedStudyBundleSource {

    override fun load(archiveName: String): Result<StudyBundle> = runCatching {
        val target = File(context.cacheDir, CACHE_DIRECTORY).resolve(archiveName.removeSuffix(ARCHIVE_SUFFIX))
        target.parentFile?.mkdirs()
        context.assets.open(archiveName).use { archive ->
            StudyBundle.unpack(
                archive = archive,
                bundleDir = target,
            )
        }
        StudyBundle.open(bundleDir = target)
    }

    private companion object {
        const val CACHE_DIRECTORY = "edu.stanford.myheartcounts/StudyBundles"
        const val ARCHIVE_SUFFIX = ".tar.zst"
    }
}
