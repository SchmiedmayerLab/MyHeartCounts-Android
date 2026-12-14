//
// This source file is part of the My Heart Counts Android open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package edu.stanford.myheartcounts.study

import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withTimeout
import org.grovealliance.core.foundation.FakeLocaleProvider
import org.grovealliance.foundation.fixtures.UUIDFixtures
import org.grovealliance.study.FakeStudyManager
import org.grovealliance.study.fixtures.StudyEnrollmentFixtures
import org.grovealliance.studydefinition.FileReference
import org.grovealliance.studydefinition.StudyBundle
import org.grovealliance.studydefinition.fixtures.FileReferenceFixtures
import org.grovealliance.studydefinition.fixtures.StudyBundleFixtures
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.util.Locale
import kotlin.time.Duration.Companion.seconds

class EnrolledStudyBundleProviderImplTest {

    @get:Rule
    val temporaryFolder = TemporaryFolder()

    private val enrolledBundle = StudyBundleFixtures.exampleBundle()
    private val first = StudyEnrollmentFixtures.create(id = UUIDFixtures.repeating('a'))
    private val second = StudyEnrollmentFixtures.create(id = UUIDFixtures.repeating('b'))
    private val studyManager = FakeStudyManager()
    private val studyBundleProvider = FakeMHCStudyBundleProvider()
    private val localeProvider = FakeLocaleProvider()
    private val welcomeArticle = FileReferenceFixtures.create(
        category = FileReference.Category.informationalArticle,
        filename = "welcome",
        fileExtension = "md",
    )
    private val provider = EnrolledStudyBundleProviderImpl(
        studyManager = studyManager,
        studyBundleProvider = studyBundleProvider,
        localeProvider = localeProvider,
        ioDispatcher = Dispatchers.Unconfined,
    )

    @Test
    fun `serves the enrollment's study bundle without waiting for the study bundle provider`() = runTest {
        // given
        studyManager.setEnrollments(enrollments = listOf(first))
        studyManager.setStudyBundle(enrollmentId = first.id, bundle = enrolledBundle)
        studyBundleProvider.stall()

        // when
        val bundle = withTimeout(timeout = 1.seconds) { provider.get() }

        // then
        assertThat(bundle.getOrNull()).isSameInstanceAs(enrolledBundle)
    }

    @Test
    fun `serves the study bundle of the enrollment with the given id`() = runTest {
        // given
        val secondBundle = copyOfExampleBundle()
        studyManager.setEnrollments(enrollments = listOf(first, second))
        studyManager.setStudyBundle(enrollmentId = first.id, bundle = enrolledBundle)
        studyManager.setStudyBundle(enrollmentId = second.id, bundle = secondBundle)

        // when
        val bundle = provider.get(enrollmentId = second.id)

        // then
        assertThat(bundle.getOrNull()).isSameInstanceAs(secondBundle)
    }

    @Test
    fun `serves the study bundle provider's bundle while not enrolled`() = runTest {
        // given
        val loadedBundle = copyOfExampleBundle()
        studyBundleProvider.setBundle(bundle = Result.success(loadedBundle))

        // when
        val bundle = provider.get()

        // then
        assertThat(bundle.getOrNull()).isSameInstanceAs(loadedBundle)
    }

    @Test
    fun `serves the study bundle provider's bundle when the enrollment has none stored`() = runTest {
        // given
        val loadedBundle = copyOfExampleBundle()
        studyManager.setEnrollments(enrollments = listOf(first))
        studyBundleProvider.setBundle(bundle = Result.success(loadedBundle))

        // when
        val bundle = provider.get(enrollmentId = first.id)

        // then
        assertThat(bundle.getOrNull()).isSameInstanceAs(loadedBundle)
    }

    @Test
    fun `fails as the study bundle provider does when neither has a bundle`() = runTest {
        // when
        val bundle = provider.get()

        // then
        assertThat(bundle.isFailure).isTrue()
    }

    @Test
    fun `resolves a file of the enrollment's study bundle in the current locale`() = runTest {
        // given
        studyManager.setEnrollments(enrollments = listOf(first))
        studyManager.setStudyBundle(enrollmentId = first.id, bundle = enrolledBundle)
        localeProvider.setCurrentLocale(locale = Locale.US)
        studyBundleProvider.stall()

        // when
        val text = withTimeout(timeout = 1.seconds) { provider.resolve(fileRef = welcomeArticle) }

        // then
        assertThat(text.getOrNull()).isEqualTo(File(enrolledBundle.bundleDir, "article/welcome+en-US.md").readText())
    }

    @Test
    fun `resolves a file the enrollment's study bundle does not hold to null`() = runTest {
        // given
        studyManager.setEnrollments(enrollments = listOf(first))
        studyManager.setStudyBundle(enrollmentId = first.id, bundle = enrolledBundle)

        // when
        val text = provider.resolve(fileRef = welcomeArticle.copy(filename = "missing"))

        // then
        assertThat(text.getOrNull()).isNull()
        assertThat(text.isSuccess).isTrue()
    }

    private fun copyOfExampleBundle(): StudyBundle {
        val copy = temporaryFolder.newFolder()
            .resolve("example.studybundle")
            .also { StudyBundleFixtures.exampleBundleDir().copyRecursively(it, overwrite = true) }
        return StudyBundle.open(copy)
    }
}
