//
// This source file is part of the My Heart Counts Android open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package edu.stanford.myheartcounts.onboarding.participantinformation

import com.google.common.truth.Truth.assertThat
import edu.stanford.myheartcounts.BuildConfig
import edu.stanford.myheartcounts.model.StudyVariant
import edu.stanford.myheartcounts.privacy.PrivacyPolicySourceImpl
import edu.stanford.myheartcounts.study.FakeMHCStudyBundleProvider
import edu.stanford.myheartcounts.study.FakeStudyVariantProvider
import kotlinx.coroutines.test.runTest
import org.grovealliance.markdown.MarkdownBlock
import org.grovealliance.studydefinition.StudyBundle
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.util.Locale

class ParticipantInformationSourceTest {

    @get:Rule
    val temporaryFolder = TemporaryFolder()

    private val variantProvider = FakeStudyVariantProvider()
    private val studyBundleProvider = FakeMHCStudyBundleProvider()

    @Test
    fun `reads the sheet and the privacy notice of a study bundle that has them`() = runTest {
        // given
        variantProvider.select(variant = StudyVariant.Imperial)
        studyBundleProvider.setBundle(bundle = Result.success(bundle(archiveName = BuildConfig.STUDY_BUNDLE_ASSET_PATH_IMPERIAL)))
        studyBundleProvider.setContentLocale(locale = Locale.UK)

        // when
        val information = source().participantInformation().getOrThrow()

        // then
        assertThat(information.sheet.blocks.filterIsInstance<MarkdownBlock.Markdown>()).isNotEmpty()
        assertThat(information.privacyNotice).isNotNull()
    }

    @Test
    fun `fails when the study bundle has no sheet`() = runTest {
        // given
        studyBundleProvider.setBundle(bundle = Result.success(bundle(archiveName = BuildConfig.STUDY_BUNDLE_ASSET_PATH_STANFORD)))

        // when
        val information = source().participantInformation()

        // then
        assertThat(information.isFailure).isTrue()
    }

    @Test
    fun `fails when the study bundle cannot be loaded`() = runTest {
        // when
        val information = source().participantInformation()

        // then
        assertThat(information.isFailure).isTrue()
    }

    private fun source() = ParticipantInformationSourceImpl(
        studyBundleProvider = studyBundleProvider,
        privacyPolicySource = PrivacyPolicySourceImpl(
            studyBundleProvider = studyBundleProvider,
            variantProvider = variantProvider,
        ),
    )

    private fun bundle(archiveName: String): StudyBundle {
        val archive = File(GENERATED_ROOT)
            .walkTopDown()
            .firstOrNull { it.isFile && it.name == archiveName }
            ?: error("No study bundle $archiveName under $GENERATED_ROOT — run ./gradlew :myheartcounts:exportStudyBundle")
        val target = File(temporaryFolder.root, archive.name.removeSuffix(ARCHIVE_SUFFIX))
        archive.inputStream().use { StudyBundle.unpack(archive = it, bundleDir = target) }
        return StudyBundle.open(target)
    }

    private companion object {
        /**
         * Root the build exports the bundle archives beneath, relative to the module directory.
         */
        const val GENERATED_ROOT = "build/generated"
        const val ARCHIVE_SUFFIX = ".tar.zst"
    }
}
