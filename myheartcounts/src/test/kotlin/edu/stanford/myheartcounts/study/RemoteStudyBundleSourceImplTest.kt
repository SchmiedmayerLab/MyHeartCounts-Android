//
// This source file is part of the My Heart Counts Android open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package edu.stanford.myheartcounts.study

import com.google.common.truth.Truth.assertThat
import edu.stanford.myheartcounts.BuildConfig
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.io.IOException
import java.util.concurrent.TimeoutException

@OptIn(ExperimentalCoroutinesApi::class)
class RemoteStudyBundleSourceImplTest {

    @get:Rule
    val temporaryFolder = TemporaryFolder()

    private val scope = TestScope(StandardTestDispatcher())
    private val archiveSource = FakeStudyBundleArchiveSource()
    private val connectivityProvider = FakeNetworkConnectivityProvider()

    @Test
    fun `opens the downloaded bundle`() = scope.runTest {
        // given
        archiveSource.setArchive(archive = exportedArchive())

        // when
        val result = source().load(archiveName = ARCHIVE_NAME)

        // then
        assertThat(result.getOrThrow().studyDefinition.studyRevision).isGreaterThan(0u)
        assertThat(archiveSource.downloads).isEqualTo(1)
    }

    @Test
    fun `fails without downloading while no backend is configured`() = scope.runTest {
        // given
        archiveSource.setAvailable(isAvailable = false)

        // when
        val result = source().load(archiveName = ARCHIVE_NAME)

        // then
        assertThat(result.exceptionOrNull()).isInstanceOf(StudyBundleLoadException.NoBackend::class.java)
        assertThat(archiveSource.downloads).isEqualTo(0)
    }

    @Test
    fun `fails at once without downloading while offline`() = scope.runTest {
        // given
        connectivityProvider.setConnected(isConnected = false)

        // when
        val result = source().load(archiveName = ARCHIVE_NAME)

        // then
        val error = result.exceptionOrNull()
        assertThat(error).isInstanceOf(StudyBundleLoadException.UnableToFetch::class.java)
        assertThat(error?.cause).isInstanceOf(IOException::class.java)
        assertThat(archiveSource.downloads).isEqualTo(0)
        assertThat(currentTime).isEqualTo(0)
    }

    @Test
    fun `a cancelled download leaves no copy behind and keeps the one in use`() = scope.runTest {
        // given
        val source = source()
        archiveSource.setArchive(archive = exportedArchive())
        val inUse = source.load(archiveName = ARCHIVE_NAME).getOrThrow()
        archiveSource.setStalls(stalls = true)
        val stalled = launch { source.load(archiveName = ARCHIVE_NAME) }
        runCurrent()

        // when
        stalled.cancel()
        advanceUntilIdle()

        // then
        assertThat(archiveSource.cancellations).isEqualTo(1)
        assertThat(inUse.bundleDir.isDirectory).isTrue()
        assertThat(inUse.bundleDir.parentFile?.parentFile?.list()).asList().containsExactly(inUse.bundleDir.parentFile?.name)
    }

    @Test
    fun `cancels a download that takes longer than a minute`() = scope.runTest {
        // given
        archiveSource.setStalls(stalls = true)

        // when
        val result = source().load(archiveName = ARCHIVE_NAME)

        // then
        val error = result.exceptionOrNull()
        assertThat(error).isInstanceOf(StudyBundleLoadException.UnableToFetch::class.java)
        assertThat(error?.cause).isInstanceOf(TimeoutException::class.java)
        assertThat(archiveSource.cancellations).isEqualTo(1)
        assertThat(currentTime).isEqualTo(DOWNLOAD_TIMEOUT_MILLIS)
    }

    @Test
    fun `lets the next download start after one was given up`() = scope.runTest {
        // given
        val source = source()
        archiveSource.setStalls(stalls = true)
        source.load(archiveName = ARCHIVE_NAME)
        archiveSource.setStalls(stalls = false)
        archiveSource.setArchive(archive = exportedArchive())

        // when
        val result = source.load(archiveName = ARCHIVE_NAME)

        // then
        assertThat(result.isSuccess).isTrue()
        assertThat(archiveSource.downloads).isEqualTo(2)
    }

    @Test
    fun `fails with a fetch error when the download fails`() = scope.runTest {
        // given
        val failure = IOException("Storage unavailable")
        archiveSource.setFailure(failure = failure)

        // when
        val result = source().load(archiveName = ARCHIVE_NAME)

        // then
        val error = result.exceptionOrNull()
        assertThat(error).isInstanceOf(StudyBundleLoadException.UnableToFetch::class.java)
        assertThat(error?.cause).isSameInstanceAs(failure)
    }

    @Test
    fun `fails with a decode error when the downloaded archive cannot be opened`() = scope.runTest {
        // given
        val corrupt = temporaryFolder.newFile("corrupt.tar.zst").apply { writeText("not an archive") }
        archiveSource.setArchive(archive = corrupt)

        // when
        val result = source().load(archiveName = ARCHIVE_NAME)

        // then
        assertThat(result.exceptionOrNull()).isInstanceOf(StudyBundleLoadException.UnableToDecode::class.java)
    }

    private fun source() = RemoteStudyBundleSourceImpl(
        cacheDirectory = temporaryFolder.root.resolve("cache"),
        archiveSource = archiveSource,
        connectivityProvider = connectivityProvider,
        ioDispatcher = StandardTestDispatcher(scheduler = scope.testScheduler),
    )

    /**
     * The exported Stanford bundle archive.
     */
    private fun exportedArchive(): File = File(GENERATED_ROOT)
        .walkTopDown()
        .firstOrNull { it.isFile && it.name == ARCHIVE_NAME }
        ?: error("No study bundle under $GENERATED_ROOT — run ./gradlew :myheartcounts:exportStudyBundle")

    private companion object {
        const val GENERATED_ROOT = "build/generated"
        const val DOWNLOAD_TIMEOUT_MILLIS = 60_000L
        val ARCHIVE_NAME: String = BuildConfig.STUDY_BUNDLE_ASSET_PATH_STANFORD
    }
}
