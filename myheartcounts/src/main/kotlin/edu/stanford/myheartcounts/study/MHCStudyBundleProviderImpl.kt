//
// This source file is part of the My Heart Counts Android open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package edu.stanford.myheartcounts.study

import edu.stanford.myheartcounts.BuildConfig
import edu.stanford.myheartcounts.model.StudyVariant
import edu.stanford.myheartcounts.overrides.AppOverridesProvider
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.grovealliance.core.coroutines.runCatchingAsync
import org.grovealliance.core.foundation.LocaleProvider
import org.grovealliance.core.logging.groveLogger
import org.grovealliance.study.StudyManager
import org.grovealliance.studydefinition.FileReference
import org.grovealliance.studydefinition.StudyBundle
import java.io.File

/**
 * Provides the study bundle of each study variant: the one published on the study's backend when it
 * can be downloaded, and the one packaged with the app otherwise. The app's overrides can select the
 * packaged bundle, or an archive of their own, instead.
 *
 * The bundle is refreshed whenever the variant changes or a backend becomes available, as it does
 * once a new participant picks their region.
 */
@Suppress("detekt:LongParameterList")
class MHCStudyBundleProviderImpl(
    private val studyManager: StudyManager,
    private val variantProvider: StudyVariantProvider,
    private val localeProvider: LocaleProvider,
    private val scope: CoroutineScope,
    private val ioDispatcher: CoroutineDispatcher,
    private val remoteSource: RemoteStudyBundleSource,
    private val packagedSource: PackagedStudyBundleSource,
    private val overridesProvider: AppOverridesProvider,
) : MHCStudyBundleProvider {
    private val logger by groveLogger()
    private val mutex = Mutex()
    private val loaded = mutableMapOf<StudyVariant, StudyBundle>()
    private val pendingLoads = mutableMapOf<StudyVariant, Deferred<Result<StudyBundle>>>()

    override fun configure() {
        scope.launch {
            combine(variantProvider.variant, remoteSource.isAvailable) { variant, isAvailable -> variant to isAvailable }
                .distinctUntilChanged()
                .collect { (variant, isAvailable) ->
                    val isLoaded = mutex.withLock { variant in loaded }
                    if (isAvailable && isLoaded) {
                        refresh(variant = variant)
                    } else {
                        get(variant = variant).onSuccess { inform(bundle = it) }
                    }
                }
        }
    }

    override suspend fun get(): Result<StudyBundle> = get(variant = variantProvider.currentVariant)

    override suspend fun refresh(): Result<StudyBundle> = refresh(variant = variantProvider.currentVariant)

    override suspend fun resolve(fileRef: FileReference): Result<String?> = get().mapCatching { bundle ->
        withContext(ioDispatcher) {
            bundle.resolve(fileRef = fileRef, locale = localeProvider.getCurrentLocale())
                ?.takeIf(File::exists)
                ?.readText()
        }
    }

    private suspend fun get(variant: StudyVariant): Result<StudyBundle> {
        val load = mutex.withLock {
            loaded[variant]?.let { return Result.success(it) }
            pendingLoads[variant]
                ?: scope.async { load(variant = variant) }.also { pendingLoads[variant] = it }
        }

        val result = load.await()
        mutex.withLock {
            result.onSuccess { loaded[variant] = it }
            if (pendingLoads[variant] === load) pendingLoads.remove(variant)
        }

        return result.onFailure { logger.e(it) { "Failed to load the bundled $variant study bundle" } }
    }

    private suspend fun refresh(variant: StudyVariant): Result<StudyBundle> =
        source(variant = variant)
            .onSuccess { bundle ->
                val previous = mutex.withLock { loaded.put(variant, bundle) }
                if (previous?.studyDefinition?.studyRevision != bundle.studyDefinition.studyRevision) inform(bundle = bundle)
            }
            .onFailure { logger.w(it) { "Kept the $variant study bundle in use; the published one could not be loaded." } }

    /**
     * The published bundle of [variant] when it can be downloaded, the packaged one otherwise.
     */
    private suspend fun load(variant: StudyVariant): Result<StudyBundle> =
        source(variant = variant)
            .onFailure { logger.w(it) { "Using the packaged $variant study bundle; the published one could not be loaded." } }
            .fold(
                onSuccess = { Result.success(it) },
                onFailure = { packagedSource.load(archiveName = archiveName(variant = variant)) },
            )

    private suspend fun inform(bundle: StudyBundle) {
        runCatchingAsync { studyManager.informAboutStudies(listOf(bundle)) }
            .onSuccess { logger.i { "Informed the study manager about revision ${bundle.studyDefinition.studyRevision}." } }
            .onFailure { logger.e(it) { "Failed to inform the study manager about the study bundle." } }
    }

    /**
     * [variant]'s bundle from the source the overrides select: the packaged one when they ask for
     * it, the published one otherwise.
     */
    private suspend fun source(variant: StudyVariant): Result<StudyBundle> {
        val archiveName = archiveName(variant = variant)
        return when (overridesProvider.currentOverrides.studyBundleOrigin) {
            StudyBundleOrigin.Packaged -> packagedSource.load(archiveName = archiveName)
            StudyBundleOrigin.Published, is StudyBundleOrigin.Archive -> remoteSource.load(archiveName = archiveName)
        }
    }

    /**
     * The archive [variant]'s bundle is packaged and published as.
     */
    private fun archiveName(variant: StudyVariant): String = when (variant) {
        StudyVariant.Stanford -> BuildConfig.STUDY_BUNDLE_ASSET_PATH_STANFORD
        StudyVariant.Imperial -> BuildConfig.STUDY_BUNDLE_ASSET_PATH_IMPERIAL
    }
}
