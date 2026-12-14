//
// This source file is part of the My Heart Counts Android open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package edu.stanford.myheartcounts.study

import edu.stanford.myheartcounts.overrides.AppOverridesProvider
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.withContext
import org.grovealliance.core.coroutines.runCatchingAsync
import java.io.File
import java.net.URL

/**
 * [StudyBundleArchiveSource] that downloads from [publishedSource], unless the overrides name an
 * archive location of their own ([StudyBundleOrigin.Archive]): that archive is then fetched instead,
 * whichever archive is asked for.
 *
 * It is available while [publishedSource] is.
 */
class OverridableStudyBundleArchiveSource(
    private val publishedSource: StudyBundleArchiveSource,
    private val overridesProvider: AppOverridesProvider,
    private val ioDispatcher: CoroutineDispatcher,
) : StudyBundleArchiveSource {

    override val isAvailable: StateFlow<Boolean> = publishedSource.isAvailable

    override suspend fun download(archiveName: String, destination: File): Result<Unit> =
        when (val origin = overridesProvider.currentOverrides.studyBundleOrigin) {
            is StudyBundleOrigin.Archive -> fetch(location = origin.location, destination = destination)
            StudyBundleOrigin.Published, StudyBundleOrigin.Packaged ->
                publishedSource.download(archiveName = archiveName, destination = destination)
        }

    /**
     * Copies the archive at [location], an `http` or `https` URL or an absolute file path, into
     * [destination].
     */
    private suspend fun fetch(location: String, destination: File): Result<Unit> = runCatchingAsync {
        withContext(ioDispatcher) {
            when {
                location.startsWith(HTTP_PREFIX) || location.startsWith(HTTPS_PREFIX) ->
                    URL(location).openStream().use { input ->
                        destination.outputStream().use { output -> input.copyTo(output) }
                    }
                location.startsWith(File.separator) -> File(location).copyTo(target = destination, overwrite = true)
                else -> throw IllegalArgumentException("'$location' is neither an http(s) URL nor an absolute path.")
            }
        }
        Unit
    }

    private companion object {
        const val HTTP_PREFIX = "http://"
        const val HTTPS_PREFIX = "https://"
    }
}
