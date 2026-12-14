//
// This source file is part of the My Heart Counts Android open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package edu.stanford.myheartcounts.study

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import org.grovealliance.studydefinition.StudyBundle
import java.io.File
import java.io.IOException
import java.util.UUID
import java.util.concurrent.TimeoutException
import kotlin.time.Duration.Companion.seconds

/**
 * Downloads the study bundles published on the study's backend.
 */
interface RemoteStudyBundleSource {

    /**
     * Whether a backend is configured to download from, which is only once the participant's region
     * is known.
     */
    val isAvailable: StateFlow<Boolean>

    /**
     * Downloads and opens the published bundle archive named [archiveName]. Fails with a
     * [StudyBundleLoadException].
     */
    suspend fun load(archiveName: String): Result<StudyBundle>
}

/**
 * Why a published study bundle could not be loaded.
 */
sealed class StudyBundleLoadException(message: String, cause: Throwable? = null) : Exception(message, cause) {

    /**
     * No backend is configured yet to download the bundle from.
     */
    class NoBackend : StudyBundleLoadException("No backend is configured to download the study bundle from.")

    /**
     * The bundle could not be downloaded.
     */
    class UnableToFetch(cause: Throwable) : StudyBundleLoadException("The study bundle could not be downloaded.", cause)

    /**
     * The downloaded bundle could not be opened.
     */
    class UnableToDecode(
        cause: Throwable,
    ) : StudyBundleLoadException("The downloaded study bundle could not be opened.", cause)
}

/**
 * Default [RemoteStudyBundleSource] implementation, downloading through [archiveSource] into
 * [cacheDirectory].
 *
 * Downloads run one at a time, each unpacked into a folder of its own. Before downloading, every
 * copy of the same archive except the most recent one, the copy in use, is removed.
 *
 * A download fails at once with [StudyBundleLoadException.UnableToFetch] while the device is
 * offline, and is cancelled once it takes longer than a minute. A download that fails or is
 * cancelled leaves no copy behind.
 */
class RemoteStudyBundleSourceImpl(
    private val cacheDirectory: File,
    private val archiveSource: StudyBundleArchiveSource,
    private val connectivityProvider: NetworkConnectivityProvider,
    private val ioDispatcher: CoroutineDispatcher,
) : RemoteStudyBundleSource {

    private val mutex = Mutex()

    override val isAvailable: StateFlow<Boolean> = archiveSource.isAvailable

    override suspend fun load(archiveName: String): Result<StudyBundle> = mutex.withLock {
        if (!isAvailable.value) return Result.failure(StudyBundleLoadException.NoBackend())
        if (!connectivityProvider.isConnected()) {
            return Result.failure(StudyBundleLoadException.UnableToFetch(cause = IOException("The device is offline.")))
        }
        val copies = cacheDirectory.resolve(CACHE_DIRECTORY).resolve(archiveName.removeSuffix(ARCHIVE_SUFFIX))
        val folder = copies.resolve(UUID.randomUUID().toString())
        val archive = folder.resolve(archiveName)
        withContext(ioDispatcher) {
            copies.listFiles()?.sortedByDescending { it.lastModified() }?.drop(1)?.forEach { it.deleteRecursively() }
            folder.mkdirs()
        }
        var isOpened = false
        try {
            download(archiveName = archiveName, archive = archive).fold(
                onSuccess = { withContext(ioDispatcher) { open(archive = archive) } },
                onFailure = { Result.failure(StudyBundleLoadException.UnableToFetch(cause = it)) },
            ).also { isOpened = it.isSuccess }
        } finally {
            withContext(NonCancellable + ioDispatcher) {
                archive.delete()
                if (!isOpened) folder.deleteRecursively()
            }
        }
    }

    /**
     * Downloads [archiveName] into [archive], cancelling the download once it takes longer than
     * [DOWNLOAD_TIMEOUT].
     */
    private suspend fun download(archiveName: String, archive: File): Result<Unit> =
        withTimeoutOrNull(timeout = DOWNLOAD_TIMEOUT) {
            archiveSource.download(archiveName = archiveName, destination = archive)
        } ?: Result.failure(TimeoutException("The download took longer than $DOWNLOAD_TIMEOUT."))

    private fun open(archive: File): Result<StudyBundle> = runCatching {
        val bundleDir = archive.resolveSibling(archive.name.removeSuffix(ARCHIVE_SUFFIX))
        archive.inputStream().use { StudyBundle.unpack(archive = it, bundleDir = bundleDir) }
        StudyBundle.open(bundleDir = bundleDir)
    }.fold(
        onSuccess = { Result.success(it) },
        onFailure = { Result.failure(StudyBundleLoadException.UnableToDecode(cause = it)) },
    )

    private companion object {
        const val CACHE_DIRECTORY = "edu.stanford.myheartcounts/StudyBundles/remote"
        const val ARCHIVE_SUFFIX = ".tar.zst"

        /**
         * How long a download may take before it is given up.
         */
        val DOWNLOAD_TIMEOUT = 60.seconds
    }
}
