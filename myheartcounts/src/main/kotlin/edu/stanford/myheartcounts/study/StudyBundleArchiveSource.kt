//
// This source file is part of the My Heart Counts Android open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package edu.stanford.myheartcounts.study

import edu.stanford.myheartcounts.firebase.MHCFirestore
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.tasks.await
import org.grovealliance.core.coroutines.runCatchingAsync
import org.grovealliance.firebase.FirebaseAppConfiguration
import java.io.File

/**
 * Downloads the study bundle archives published on the study's backend.
 */
interface StudyBundleArchiveSource {

    /**
     * Whether a backend is configured to download from, which is only once the participant's region
     * is known.
     */
    val isAvailable: StateFlow<Boolean>

    /**
     * Downloads the published archive named [archiveName] into [destination]. A cancelled call
     * stops the download.
     */
    suspend fun download(archiveName: String, destination: File): Result<Unit>
}

/**
 * Default [StudyBundleArchiveSource] implementation, downloading from the public folder of the
 * backend's Cloud Storage.
 */
class StudyBundleArchiveSourceImpl(
    private val firebaseAppConfiguration: FirebaseAppConfiguration,
    private val firestore: MHCFirestore,
) : StudyBundleArchiveSource {

    override val isAvailable: StateFlow<Boolean> = firebaseAppConfiguration.isConfigured

    override suspend fun download(archiveName: String, destination: File): Result<Unit> = runCatchingAsync {
        val task = firestore.publicFile(name = archiveName).getFile(destination)
        try {
            task.await()
        } finally {
            if (!task.isComplete) task.cancel()
        }
        Unit
    }
}
