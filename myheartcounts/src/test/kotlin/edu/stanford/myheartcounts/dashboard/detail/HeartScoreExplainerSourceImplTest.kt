//
// This source file is part of the My Heart Counts Android open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package edu.stanford.myheartcounts.dashboard.detail

import com.google.common.truth.Truth.assertThat
import edu.stanford.myheartcounts.dashboard.HeartScoreComponent
import edu.stanford.myheartcounts.study.FakeEnrolledStudyBundleProvider
import kotlinx.coroutines.test.runTest
import org.grovealliance.markdown.MarkdownBlock
import org.grovealliance.studydefinition.StudyBundle
import org.grovealliance.studydefinition.fixtures.StudyBundleFixtures
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class HeartScoreExplainerSourceImplTest {

    @get:Rule
    val temporaryFolder = TemporaryFolder()

    private val enrolledStudyBundleProvider = FakeEnrolledStudyBundleProvider()
    private val source = HeartScoreExplainerSourceImpl(enrolledStudyBundleProvider = enrolledStudyBundleProvider)

    @Test
    fun `reads each component's explanation from the study bundle of the participant's enrollment`() = runTest {
        // given
        enrolledStudyBundleProvider.setBundle(bundle = Result.success(bundleWithExplainers()))

        // when
        val explanations = HeartScoreComponent.entries.associateWith { source.document(component = it)?.text() }

        // then
        assertThat(explanations).isEqualTo(HeartScoreComponent.entries.associateWith { "Explains ${filename(it)}." })
        assertThat(enrolledStudyBundleProvider.requestedEnrollmentIds).containsExactlyElementsIn(
            HeartScoreComponent.entries.map { null },
        )
    }

    @Test
    fun `has no explanation when the study bundle holds none`() = runTest {
        // given
        enrolledStudyBundleProvider.setBundle(bundle = Result.success(StudyBundleFixtures.exampleBundle()))

        // when
        val explanation = source.document(component = HeartScoreComponent.Sleep)

        // then
        assertThat(explanation).isNull()
    }

    @Test
    fun `has no explanation when no study bundle can be loaded`() = runTest {
        // given
        enrolledStudyBundleProvider.setBundle(bundle = Result.failure(IllegalStateException("unavailable")))

        // when
        val explanation = source.document(component = HeartScoreComponent.Sleep)

        // then
        assertThat(explanation).isNull()
    }

    /**
     * A copy of the example bundle holding an explanation of every component, naming its file.
     */
    private fun bundleWithExplainers(): StudyBundle {
        val copy = temporaryFolder.newFolder()
            .resolve("example.studybundle")
            .also { StudyBundleFixtures.exampleBundleDir().copyRecursively(it, overwrite = true) }
        val explainers = File(copy, "hhdExplainer").also { it.mkdirs() }
        HeartScoreComponent.entries.forEach { component ->
            File(explainers, "${filename(component)}+en-US.md").writeText("Explains ${filename(component)}.")
        }
        return StudyBundle.open(copy)
    }

    private fun filename(component: HeartScoreComponent): String = when (component) {
        HeartScoreComponent.ExerciseMinutes -> "ExerciseMinutes"
        HeartScoreComponent.StepCount -> "StepCount"
        HeartScoreComponent.Sleep -> "Sleep"
        HeartScoreComponent.Diet -> "DietScore"
        HeartScoreComponent.MentalWellbeing -> "MentalWellbeing"
        HeartScoreComponent.BloodPressure -> "BloodPressure"
        HeartScoreComponent.BloodLipids -> "BloodLipids"
        HeartScoreComponent.BloodGlucose -> "BloodGlucose"
        HeartScoreComponent.BodyMassIndex -> "BMI"
        HeartScoreComponent.NicotineExposure -> "NicotineExposure"
    }

    private fun org.grovealliance.markdown.MarkdownDocument.text(): String =
        blocks.filterIsInstance<MarkdownBlock.Markdown>().joinToString(separator = "\n") { it.rawContents.trim() }
}
