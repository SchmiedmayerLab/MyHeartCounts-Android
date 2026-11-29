//
// This source file is part of the My Heart Counts Android open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package edu.stanford.myheartcounts.study

import android.content.Context
import edu.stanford.myheartcounts.firebase.MHCFirestore
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import org.grovealliance.core.coroutines.runCatchingAsync
import org.grovealliance.firebase.FirebaseAppConfiguration
import org.grovealliance.studydefinition.StudyBundle
import java.io.File
import java.util.UUID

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
 * Default [RemoteStudyBundleSource] implementation, downloading from the public folder of the
 * backend's Cloud Storage.
 *
 * Downloads run one at a time, each unpacked into a folder of its own. Before downloading, every
 * copy of the same archive except the most recent one, the copy in use, is removed.
 */
class RemoteStudyBundleSourceImpl(
    private val context: Context,
    private val firebaseAppConfiguration: FirebaseAppConfiguration,
    private val firestore: MHCFirestore,
    private val ioDispatcher: CoroutineDispatcher,
) : RemoteStudyBundleSource {

    private val mutex = Mutex()

    override val isAvailable: StateFlow<Boolean> = firebaseAppConfiguration.isConfigured

    override suspend fun load(archiveName: String): Result<StudyBundle> = mutex.withLock {
        if (!isAvailable.value) return Result.failure(StudyBundleLoadException.NoBackend())
        val copies = File(context.cacheDir, CACHE_DIRECTORY).resolve(archiveName.removeSuffix(ARCHIVE_SUFFIX))
        val folder = copies.resolve(UUID.randomUUID().toString())
        val archive = folder.resolve(archiveName)
        withContext(ioDispatcher) {
            copies.listFiles()?.sortedByDescending { it.lastModified() }?.drop(1)?.forEach { it.deleteRecursively() }
            folder.mkdirs()
        }
        val result = runCatchingAsync { firestore.publicFile(name = archiveName).getFile(archive).await() }.fold(
            onSuccess = { withContext(ioDispatcher) { open(archive = archive) } },
            onFailure = { Result.failure(StudyBundleLoadException.UnableToFetch(cause = it)) },
        )
        withContext(ioDispatcher) {
            archive.delete()
            if (result.isFailure) folder.deleteRecursively()
        }
        result
    }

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
    }
}
