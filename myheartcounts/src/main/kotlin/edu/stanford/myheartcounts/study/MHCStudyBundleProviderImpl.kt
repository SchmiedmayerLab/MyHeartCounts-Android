//
// This source file is part of the My Heart Counts Android open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package edu.stanford.myheartcounts.study

import android.content.Context
import edu.stanford.myheartcounts.BuildConfig
import edu.stanford.myheartcounts.model.StudyVariant
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.async
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.grovealliance.core.coroutines.runCatchingAsync
import org.grovealliance.core.logging.groveLogger
import org.grovealliance.study.StudyManager
import org.grovealliance.studydefinition.FileReference
import org.grovealliance.studydefinition.StudyBundle
import java.io.File

/**
 * Provides the study bundle of each study variant shipped with the app.
 *
 * The packaged archive is unpacked into the cache directory on each load, since a bundle must be
 * read from a directory on disk.
 */
class MHCStudyBundleProviderImpl(
    private val context: Context,
    private val studyManager: StudyManager,
    private val variantProvider: StudyVariantProvider,
    private val scope: CoroutineScope,
    private val ioDispatcher: CoroutineDispatcher,
) : MHCStudyBundleProvider {
    private val logger by groveLogger()
    private val mutex = Mutex()
    private val loaded = mutableMapOf<StudyVariant, StudyBundle>()
    private val pendingLoads = mutableMapOf<StudyVariant, Deferred<Result<StudyBundle>>>()

    override fun configure() {
        scope.launch {
            variantProvider.variant.collect { variant -> get(variant = variant).onSuccess { inform(bundle = it) } }
        }
    }

    override suspend fun get(): Result<StudyBundle> = get(variant = variantProvider.currentVariant)

    override suspend fun resolve(fileRef: FileReference): Result<String?> = get().mapCatching { bundle ->
        withContext(ioDispatcher) {
            bundle.resolve(fileRef = fileRef, locale = variantProvider.contentLocale())
                ?.takeIf(File::exists)
                ?.readText()
        }
    }

    private suspend fun get(variant: StudyVariant): Result<StudyBundle> {
        val load = mutex.withLock {
            loaded[variant]?.let { return Result.success(it) }
            pendingLoads[variant]
                ?: scope.async { runCatchingAsync { unpack(variant = variant) } }.also { pendingLoads[variant] = it }
        }

        val result = load.await()
        mutex.withLock {
            result.onSuccess { loaded[variant] = it }
            if (pendingLoads[variant] === load) pendingLoads.remove(variant)
        }

        return result.onFailure { logger.e(it) { "Failed to load the bundled $variant study bundle" } }
    }

    /**
     * Extracts [variant]'s packaged archive into the cache directory and opens the bundle it holds.
     */
    private fun unpack(variant: StudyVariant): StudyBundle {
        val archiveName = archiveName(variant = variant)
        val target = File(context.cacheDir, CACHE_DIRECTORY).resolve(archiveName.removeSuffix(ARCHIVE_SUFFIX))
        target.parentFile?.mkdirs()
        context.assets.open(archiveName).use { archive ->
            StudyBundle.unpack(
                archive = archive,
                bundleDir = target,
            )
        }
        return StudyBundle.open(bundleDir = target)
    }

    private suspend fun inform(bundle: StudyBundle) {
        runCatchingAsync { studyManager.informAboutStudies(listOf(bundle)) }
            .onSuccess { logger.i { "Informed the study manager about revision ${bundle.studyDefinition.studyRevision}." } }
            .onFailure { logger.e(it) { "Failed to inform the study manager about the study bundle." } }
    }

    /**
     * The archive [variant]'s bundle is packaged as.
     */
    private fun archiveName(variant: StudyVariant): String = when (variant) {
        StudyVariant.Stanford -> BuildConfig.STUDY_BUNDLE_ASSET_PATH_STANFORD
        StudyVariant.Imperial -> BuildConfig.STUDY_BUNDLE_ASSET_PATH_IMPERIAL
    }

    private companion object {
        const val CACHE_DIRECTORY = "edu.stanford.myheartcounts/StudyBundles"

        /**
         * The archive is named after the bundle directory it holds, plus the compression suffix.
         */
        const val ARCHIVE_SUFFIX = ".tar.zst"
    }
}
