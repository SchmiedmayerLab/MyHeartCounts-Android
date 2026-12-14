//
// This source file is part of the My Heart Counts Android open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package edu.stanford.myheartcounts.study

import edu.stanford.myheartcounts.BuildConfig
import edu.stanford.myheartcounts.model.StudyVariant
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.getAndUpdate
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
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
 * can be downloaded, and the one packaged with the app otherwise.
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
) : MHCStudyBundleProvider {
    private val logger by groveLogger()
    private val mutex = Mutex()
    private val loaded = MutableStateFlow<Map<StudyVariant, StudyBundle>>(emptyMap())
    private val pendingLoads = mutableMapOf<StudyVariant, Deferred<Result<StudyBundle>>>()

    override val bundle: StateFlow<StudyBundle?> = combine(variantProvider.variant, loaded) { variant, bundles -> bundles[variant] }
        .stateIn(
            scope = scope,
            started = SharingStarted.Eagerly,
            initialValue = null,
        )

    override val currentBundle: StudyBundle?
        get() = loaded.value[variantProvider.currentVariant]

    override fun configure() {
        scope.launch {
            combine(variantProvider.variant, remoteSource.isAvailable) { variant, isAvailable -> variant to isAvailable }
                .distinctUntilChanged()
                .collect { (variant, isAvailable) ->
                    val isLoaded = mutex.withLock { variant in loaded.value }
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
            loaded.value[variant]?.let { return Result.success(it) }
            pendingLoads[variant]
                ?: scope.async { load(variant = variant) }.also { pendingLoads[variant] = it }
        }

        val result = load.await()
        mutex.withLock {
            result.onSuccess { bundle -> loaded.update { it + (variant to bundle) } }
            if (pendingLoads[variant] === load) pendingLoads.remove(variant)
        }

        return result.onFailure { logger.e(it) { "Failed to load the bundled $variant study bundle" } }
    }

    private suspend fun refresh(variant: StudyVariant): Result<StudyBundle> =
        remoteSource.load(archiveName = archiveName(variant = variant))
            .onSuccess { bundle ->
                val previous = mutex.withLock { loaded.getAndUpdate { it + (variant to bundle) }[variant] }
                if (previous?.studyDefinition?.studyRevision != bundle.studyDefinition.studyRevision) inform(bundle = bundle)
            }
            .onFailure { logger.w(it) { "Kept the $variant study bundle in use; the published one could not be loaded." } }

    /**
     * The published bundle of [variant] when it can be downloaded, the packaged one otherwise.
     */
    private suspend fun load(variant: StudyVariant): Result<StudyBundle> =
        remoteSource.load(archiveName = archiveName(variant = variant))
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
     * The archive [variant]'s bundle is packaged and published as.
     */
    private fun archiveName(variant: StudyVariant): String = when (variant) {
        StudyVariant.Stanford -> BuildConfig.STUDY_BUNDLE_ASSET_PATH_STANFORD
        StudyVariant.Imperial -> BuildConfig.STUDY_BUNDLE_ASSET_PATH_IMPERIAL
    }
}
