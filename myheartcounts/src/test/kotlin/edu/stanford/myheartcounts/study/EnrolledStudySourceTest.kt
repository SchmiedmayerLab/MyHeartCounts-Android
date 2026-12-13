//
// This source file is part of the My Heart Counts Android open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package edu.stanford.myheartcounts.study

import com.google.common.truth.Truth.assertThat
import edu.stanford.myheartcounts.model.StudyVariant
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.grovealliance.core.foundation.FakeLocaleProvider
import org.grovealliance.foundation.fixtures.UUIDFixtures
import org.grovealliance.study.FakeStudyManager
import org.grovealliance.study.fixtures.StudyEnrollmentFixtures
import org.grovealliance.studydefinition.StudyBundle
import org.grovealliance.studydefinition.fixtures.StudyBundleFixtures
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.time.Instant
import java.util.Locale

class EnrolledStudySourceTest {

    @get:Rule
    val temporaryFolder = TemporaryFolder()

    private val enrollment = StudyEnrollmentFixtures.create(
        id = UUIDFixtures.repeating('e'),
        enrollmentDate = Instant.parse("2026-01-01T09:30:00Z"),
        studyId = UUIDFixtures.repeating('1'),
        studyRevision = 1u,
    )
    private val studyManager = FakeStudyManager()
    private val variantProvider = FakeStudyVariantProvider()
    private val localeProvider = FakeLocaleProvider()
    private val source = EnrolledStudySourceImpl(
        studyManager = studyManager,
        variantProvider = variantProvider,
        localeProvider = localeProvider,
    )

    @Test
    fun `describes no study while not enrolled`() = runTest {
        // when
        val enrolledStudy = source.enrolledStudy().first()

        // then
        assertThat(enrolledStudy).isNull()
    }

    @Test
    fun `describes the enrolled study from the study bundle stored with the enrollment`() = runTest {
        // given
        studyManager.setEnrollments(enrollments = listOf(enrollment))
        studyManager.setStudyBundle(
            enrollmentId = enrollment.id,
            bundle = StudyBundleFixtures.exampleBundle(),
        )

        // when
        val enrolledStudy = source.enrolledStudy().first()

        // then
        assertThat(enrolledStudy).isEqualTo(
            EnrolledStudyFixtures.create(
                title = "Example Study",
                shortExplanation = "An example study.",
                enrollmentDate = Instant.parse("2026-01-01T09:30:00Z"),
            ),
        )
    }

    @Test
    fun `describes an enrollment without a stored study bundle without its description`() = runTest {
        // given
        studyManager.setEnrollments(enrollments = listOf(enrollment))

        // when
        val enrolledStudy = source.enrolledStudy().first()

        // then
        assertThat(enrolledStudy).isEqualTo(
            EnrolledStudyFixtures.create(enrollmentDate = Instant.parse("2026-01-01T09:30:00Z")),
        )
    }

    @Test
    fun `describes the study again once the enrollment moves to a newer revision`() = runTest {
        // given
        studyManager.setEnrollments(enrollments = listOf(enrollment))
        studyManager.setStudyBundle(
            enrollmentId = enrollment.id,
            bundle = StudyBundleFixtures.exampleBundle(),
        )
        val emitted = mutableListOf<EnrolledStudy?>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { source.enrolledStudy().toList(emitted) }

        // when
        studyManager.informAboutStudies(studyBundles = listOf(bundle(revision = 2, title = "Example Study, revised")))

        // then
        assertThat(emitted.map { it?.title }).containsExactly("Example Study", "Example Study, revised").inOrder()
    }

    @Test
    fun `describes the study again when the study variant changes`() = runTest {
        // given
        studyManager.setEnrollments(enrollments = listOf(enrollment))
        studyManager.setStudyBundle(
            enrollmentId = enrollment.id,
            bundle = bundle(revision = 1, title = "Example Study", germanTitle = "Beispielstudie"),
        )
        val emitted = mutableListOf<EnrolledStudy?>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { source.enrolledStudy().toList(emitted) }

        // when
        localeProvider.setCurrentLocale(locale = Locale.GERMANY)
        variantProvider.select(variant = StudyVariant.Imperial)

        // then
        assertThat(emitted.map { it?.title }).containsExactly("Example Study", "Beispielstudie").inOrder()
    }

    /**
     * A copy of the example bundle at [revision], titled [title] and, when given, [germanTitle] in German.
     */
    private fun bundle(revision: Int, title: String, germanTitle: String? = null): StudyBundle {
        val copy = temporaryFolder.newFolder()
            .resolve("example.studybundle")
            .also { StudyBundleFixtures.exampleBundleDir().copyRecursively(it, overwrite = true) }
        val titles = listOfNotNull("\"en-US\": \"$title\"", germanTitle?.let { "\"de-DE\": \"$it\"" })
        val definition = File(copy, "definition.json")
        definition.writeText(
            definition.readText()
                .replace("\"studyRevision\": 1", "\"studyRevision\": $revision")
                .replace("\"en-US\": \"Example Study\"", titles.joinToString(separator = ", ")),
        )
        return StudyBundle.open(copy)
    }
}
