//
// This source file is part of the My Heart Counts Android open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package edu.stanford.myheartcounts.study

import com.google.common.truth.Truth.assertThat
import edu.stanford.myheartcounts.BuildConfig
import edu.stanford.myheartcounts.model.StudyVariant
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.grovealliance.core.foundation.FakeLocaleProvider
import org.grovealliance.study.FakeStudyManager
import org.grovealliance.study.fixtures.StudyEnrollmentFixtures
import org.grovealliance.studydefinition.StudyBundle
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

@OptIn(ExperimentalCoroutinesApi::class)
class MHCStudyBundleProviderImplTest {

    @get:Rule
    val temporaryFolder = TemporaryFolder()

    private val scope = TestScope(StandardTestDispatcher())
    private val studyManager = FakeStudyManager()
    private val variantProvider = FakeStudyVariantProvider()
    private val remoteSource = FakeRemoteStudyBundleSource()
    private val packagedSource = FakePackagedStudyBundleSource()
    private val packaged: StudyBundle by lazy { bundle(name = "packaged") }
    private val published: StudyBundle by lazy { bundle(name = "published") }
    private val newer: StudyBundle by lazy { bundle(name = "newer", revisionOffset = 1) }

    @Before
    fun setup() {
        packagedSource.setResult(result = Result.success(packaged))
    }

    @Test
    fun `uses the published bundle when it can be downloaded`() = scope.runTest {
        // given
        remoteSource.setResult(result = Result.success(published))

        // when
        val bundle = provider().get().getOrThrow()

        // then
        assertThat(bundle).isSameInstanceAs(published)
    }

    @Test
    fun `falls back to the packaged bundle when the published one cannot be loaded`() = scope.runTest {
        // given
        remoteSource.setResult(result = Result.failure(StudyBundleLoadException.UnableToFetch(cause = IllegalStateException())))

        // when
        val bundle = provider().get().getOrThrow()

        // then
        assertThat(bundle).isSameInstanceAs(packaged)
    }

    @Test
    fun `makes a newer published revision current and migrates the enrollment`() = scope.runTest {
        // given
        val provider = provider()
        provider.get()
        studyManager.setEnrollments(
            listOf(
                StudyEnrollmentFixtures.create(
                    studyId = packaged.id,
                    studyRevision = packaged.studyDefinition.studyRevision,
                ),
            ),
        )
        remoteSource.setResult(result = Result.success(newer))

        // when
        provider.refresh()

        // then
        assertThat(provider.get().getOrThrow()).isSameInstanceAs(newer)
        assertThat(studyManager.studyEnrollments().single().studyRevision).isEqualTo(newer.studyDefinition.studyRevision)
    }

    @Test
    fun `keeps the bundle in use when the refresh fails`() = scope.runTest {
        // given
        remoteSource.setResult(result = Result.success(published))
        val provider = provider()
        provider.get()
        remoteSource.setResult(result = Result.failure(StudyBundleLoadException.UnableToFetch(cause = IllegalStateException())))

        // when
        val refreshed = provider.refresh()

        // then
        assertThat(refreshed.exceptionOrNull()).isInstanceOf(StudyBundleLoadException.UnableToFetch::class.java)
        assertThat(provider.get().getOrThrow()).isSameInstanceAs(published)
    }

    @Test
    fun `refreshes once a backend becomes available`() = scope.runTest {
        // given
        val provider = provider()
        provider.configure()
        advanceUntilIdle()
        remoteSource.setResult(result = Result.success(published))

        // when
        remoteSource.setAvailable(isAvailable = true)
        advanceUntilIdle()

        // then
        assertThat(provider.get().getOrThrow()).isSameInstanceAs(published)
    }

    @Test
    fun `loads the new variant without waiting for a stalled download of the previous one`() = scope.runTest {
        // given
        remoteSource.setAvailable(isAvailable = true)
        remoteSource.setResult(result = Result.success(published))
        remoteSource.stall(archiveName = STANFORD_ARCHIVE)
        val provider = provider()
        val stanford = async { provider.get() }
        runCurrent()

        // when
        variantProvider.select(variant = StudyVariant.Imperial)
        val imperial = provider.get()

        // then
        assertThat(imperial.getOrThrow()).isSameInstanceAs(published)
        assertThat(stanford.await().exceptionOrNull()).isInstanceOf(StudyBundleLoadException.UnableToFetch::class.java)
        assertThat(remoteSource.cancellations).isEqualTo(1)
        assertThat(currentTime).isEqualTo(0)
    }

    @Test
    fun `answers a request for the current source while the change to it is still being handled`() = scope.runTest {
        // given
        val provider = provider()
        provider.configure()
        advanceUntilIdle()
        remoteSource.setResult(result = Result.success(published))
        remoteSource.stall(archiveName = STANFORD_ARCHIVE)

        // when
        remoteSource.setAvailable(isAvailable = true)
        val request = async { provider.get() }
        advanceUntilIdle()
        remoteSource.release(archiveName = STANFORD_ARCHIVE)

        // then
        assertThat(request.await().getOrThrow()).isSameInstanceAs(published)
        assertThat(remoteSource.cancellations).isEqualTo(0)
    }

    @Test
    fun `loads a variant again after switching away from it and back`() = scope.runTest {
        // given
        remoteSource.setAvailable(isAvailable = true)
        remoteSource.setResult(result = Result.success(published))
        remoteSource.stall(archiveName = STANFORD_ARCHIVE)
        val provider = provider()
        val first = async { provider.get() }
        runCurrent()
        variantProvider.select(variant = StudyVariant.Imperial)
        provider.get()
        remoteSource.release(archiveName = STANFORD_ARCHIVE)

        // when
        variantProvider.select(variant = StudyVariant.Stanford)
        val again = provider.get()

        // then
        assertThat(first.await().isFailure).isTrue()
        assertThat(again.getOrThrow()).isSameInstanceAs(published)
    }

    @Test
    fun `a cancelled request leaves the load it shares to the others`() = scope.runTest {
        // given
        remoteSource.setAvailable(isAvailable = true)
        remoteSource.setResult(result = Result.success(published))
        remoteSource.stall(archiveName = STANFORD_ARCHIVE)
        val provider = provider()
        val cancelled = async { provider.get() }
        val other = async { provider.get() }
        runCurrent()

        // when
        cancelled.cancel()
        runCurrent()
        val later = async { provider.get() }
        runCurrent()
        remoteSource.release(archiveName = STANFORD_ARCHIVE)

        // then
        assertThat(other.await().getOrThrow()).isSameInstanceAs(published)
        assertThat(later.await().getOrThrow()).isSameInstanceAs(published)
        assertThat(cancelled.isCancelled).isTrue()
        assertThat(remoteSource.cancellations).isEqualTo(0)
        assertThat(remoteSource.loads).isEqualTo(1)
    }

    @Test
    fun `serves the published bundle instead of the packaged one once a backend appears`() = scope.runTest {
        // given
        val provider = provider()
        val beforeBackend = provider.get().getOrThrow()
        remoteSource.setResult(result = Result.success(published))

        // when
        remoteSource.setAvailable(isAvailable = true)
        val afterBackend = provider.get().getOrThrow()

        // then
        assertThat(beforeBackend).isSameInstanceAs(packaged)
        assertThat(afterBackend).isSameInstanceAs(published)
    }

    @Test
    fun `cancels a refresh for the previous variant when the variant changes`() = scope.runTest {
        // given
        remoteSource.setAvailable(isAvailable = true)
        remoteSource.setResult(result = Result.success(published))
        remoteSource.stall(archiveName = STANFORD_ARCHIVE)
        val provider = provider()
        val refresh = async { provider.refresh() }
        runCurrent()

        // when
        variantProvider.select(variant = StudyVariant.Imperial)
        provider.get()

        // then
        assertThat(refresh.await().exceptionOrNull()).isInstanceOf(StudyBundleLoadException.UnableToFetch::class.java)
        assertThat(remoteSource.cancellations).isEqualTo(1)
    }

    private fun provider() = MHCStudyBundleProviderImpl(
        studyManager = studyManager,
        variantProvider = variantProvider,
        localeProvider = FakeLocaleProvider(),
        scope = scope.backgroundScope,
        ioDispatcher = StandardTestDispatcher(scheduler = scope.testScheduler),
        remoteSource = remoteSource,
        packagedSource = packagedSource,
    )

    /**
     * The exported Stanford bundle unpacked as [name], its revision raised by [revisionOffset].
     */
    private fun bundle(name: String, revisionOffset: Int = 0): StudyBundle {
        val archive = File(GENERATED_ROOT)
            .walkTopDown()
            .firstOrNull { it.isFile && it.name == BuildConfig.STUDY_BUNDLE_ASSET_PATH_STANFORD }
            ?: error("No study bundle under $GENERATED_ROOT — run ./gradlew :myheartcounts:exportStudyBundle")
        val target = temporaryFolder.root.resolve(name).resolve(archive.name.removeSuffix(ARCHIVE_SUFFIX))
        archive.inputStream().use { StudyBundle.unpack(archive = it, bundleDir = target) }
        if (revisionOffset != 0) {
            val definition = target.resolve(DEFINITION_FILENAME)
            val revision = REVISION.find(definition.readText())?.groupValues?.get(1)?.toInt()
                ?: error("No study revision in $definition")
            definition.writeText(definition.readText().replace(REVISION, "\"studyRevision\":${revision + revisionOffset}"))
        }
        return StudyBundle.open(bundleDir = target)
    }

    private companion object {
        const val GENERATED_ROOT = "build/generated"
        const val ARCHIVE_SUFFIX = ".tar.zst"
        const val DEFINITION_FILENAME = "definition.json"
        val STANFORD_ARCHIVE: String = BuildConfig.STUDY_BUNDLE_ASSET_PATH_STANFORD
        val REVISION = Regex("\"studyRevision\":(\\d+)")
    }
}
