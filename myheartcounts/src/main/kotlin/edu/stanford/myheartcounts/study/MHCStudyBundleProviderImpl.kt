//
// This source file is part of the My Heart Counts Android open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package edu.stanford.myheartcounts.study

import edu.stanford.myheartcounts.BuildConfig
import edu.stanford.myheartcounts.model.StudyVariant
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.async
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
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
 * The bundle belongs to its source, the variant together with whether a backend is configured. When
 * the source changes, a running download for the previous source is cancelled and its bundle is
 * dropped, so a request never waits on, or is answered by, the previous source. The bundle is loaded
 * again whenever the source changes, as it does once a new participant picks their region.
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
    private var source: Source? = null
    private var loaded: StudyBundle? = null
    private var pendingLoad: Deferred<Result<StudyBundle>>? = null
    private var pendingRefresh: Deferred<Result<StudyBundle>>? = null

    override fun configure() {
        scope.launch {
            combine(variantProvider.variant, remoteSource.isAvailable) { _, _ -> Unit }
                .collectLatest { get().onSuccess { inform(bundle = it) } }
        }
    }

    override suspend fun get(): Result<StudyBundle> {
        lateinit var source: Source
        val load = mutex.withLock {
            source = currentSource()
            select(source = source)
            loaded?.let { return Result.success(it) }
            pendingLoad?.takeUnless { it.isCompleted }
                ?: scope.async { load(variant = source.variant) }.also { pendingLoad = it }
        }
        val result = await(load = load)
        mutex.withLock {
            if (pendingLoad === load) pendingLoad = null
            if (this.source == source) result.onSuccess { loaded = it }
        }
        return result.onFailure { logger.e(it) { "Failed to load the ${source.variant} study bundle" } }
    }

    override suspend fun refresh(): Result<StudyBundle> {
        lateinit var source: Source
        val refresh = mutex.withLock {
            source = currentSource()
            select(source = source)
            pendingRefresh?.takeUnless { it.isCompleted }
                ?: scope.async { remoteSource.load(archiveName = archiveName(variant = source.variant)) }
                    .also { pendingRefresh = it }
        }
        val result = await(load = refresh)
        return result
            .onSuccess { bundle ->
                val isCurrent = mutex.withLock {
                    if (pendingRefresh === refresh) pendingRefresh = null
                    this.source == source
                }
                if (!isCurrent) return@onSuccess
                val previous = mutex.withLock { loaded.also { loaded = bundle } }
                if (previous?.studyDefinition?.studyRevision != bundle.studyDefinition.studyRevision) inform(bundle = bundle)
            }
            .onFailure { logger.w(it) { "Kept the ${source.variant} study bundle in use; the published one could not be loaded." } }
    }

    override suspend fun resolve(fileRef: FileReference): Result<String?> = get().mapCatching { bundle ->
        withContext(ioDispatcher) {
            bundle.resolve(fileRef = fileRef, locale = localeProvider.getCurrentLocale())
                ?.takeIf(File::exists)
                ?.readText()
        }
    }

    /**
     * Makes [source] current, cancelling the loads of the previous source and dropping its bundle.
     * Must be called while holding [mutex]. A load is cleared only here or once it has completed, so
     * a caller giving up on a load leaves it to the others.
     */
    private fun select(source: Source) {
        if (this.source == source) return
        this.source = source
        loaded = null
        pendingLoad?.cancel()
        pendingLoad = null
        pendingRefresh?.cancel()
        pendingRefresh = null
    }

    /**
     * The result of [load], or a [StudyBundleLoadException.UnableToFetch] when [load] was cancelled
     * because the source changed. Rethrows when the caller itself is cancelled.
     */
    private suspend fun await(load: Deferred<Result<StudyBundle>>): Result<StudyBundle> = try {
        load.await()
    } catch (cancellation: CancellationException) {
        currentCoroutineContext().ensureActive()
        Result.failure(StudyBundleLoadException.UnableToFetch(cause = cancellation))
    }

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

    /**
     * Hands [bundle] to the study manager. A migration it starts runs to its end even when the
     * caller is cancelled.
     */
    private suspend fun inform(bundle: StudyBundle) {
        withContext(NonCancellable) { runCatchingAsync { studyManager.informAboutStudies(listOf(bundle)) } }
            .onSuccess { logger.i { "Informed the study manager about revision ${bundle.studyDefinition.studyRevision}." } }
            .onFailure { logger.e(it) { "Failed to inform the study manager about the study bundle." } }
    }

    private fun currentSource(): Source = Source(
        variant = variantProvider.currentVariant,
        isBackendAvailable = remoteSource.isAvailable.value,
    )

    /**
     * The archive [variant]'s bundle is packaged and published as.
     */
    private fun archiveName(variant: StudyVariant): String = when (variant) {
        StudyVariant.Stanford -> BuildConfig.STUDY_BUNDLE_ASSET_PATH_STANFORD
        StudyVariant.Imperial -> BuildConfig.STUDY_BUNDLE_ASSET_PATH_IMPERIAL
    }

    /**
     * Where a study bundle comes from: the variant's archive, downloaded from the backend once one is
     * configured.
     */
    private data class Source(
        val variant: StudyVariant,
        val isBackendAvailable: Boolean,
    )
}
