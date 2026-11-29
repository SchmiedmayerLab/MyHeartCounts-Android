//
// This source file is part of the My Heart Counts Android open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package edu.stanford.myheartcounts.privacy

import edu.stanford.myheartcounts.model.StudyVariant
import edu.stanford.myheartcounts.study.MHCStudyBundleProvider
import edu.stanford.myheartcounts.study.StudyBundleFiles
import edu.stanford.myheartcounts.study.StudyVariantProvider
import org.grovealliance.markdown.MarkdownDocument

/**
 * Finds the privacy policy of the participant's study variant.
 */
interface PrivacyPolicySource {

    /**
     * The privacy notice in the study bundle when it has one, and the variant's privacy policy
     * website otherwise. Fails when there is neither, and when the study bundle cannot be read.
     */
    suspend fun privacyPolicy(): Result<PrivacyPolicy>
}

/**
 * Where a study variant's privacy policy is found.
 */
sealed interface PrivacyPolicy {

    /**
     * A privacy notice shipped in the study bundle, presented in the app.
     *
     * @property document the notice's content
     */
    data class Notice(val document: MarkdownDocument) : PrivacyPolicy

    /**
     * A privacy policy published on a website.
     *
     * @property url the privacy policy's address
     */
    data class Website(val url: String) : PrivacyPolicy
}

/**
 * Default [PrivacyPolicySource] implementation.
 */
class PrivacyPolicySourceImpl(
    private val studyBundleProvider: MHCStudyBundleProvider,
    private val variantProvider: StudyVariantProvider,
) : PrivacyPolicySource {

    override suspend fun privacyPolicy(): Result<PrivacyPolicy> =
        studyBundleProvider.resolve(fileRef = StudyBundleFiles.Consent.PRIVACY_NOTICE).mapCatching { notice ->
            notice?.let { PrivacyPolicy.Notice(document = MarkdownDocument.process(text = it)) }
                ?: website(variant = variantProvider.currentVariant)?.let { PrivacyPolicy.Website(url = it) }
                ?: error("The study variant has neither a privacy notice nor a privacy policy website")
        }

    private fun website(variant: StudyVariant): String? = when (variant) {
        StudyVariant.Stanford -> STANFORD_WEBSITE
        StudyVariant.Imperial -> null
    }

    private companion object {
        const val STANFORD_WEBSITE = "https://myheartcounts.stanford.edu/privacy"
    }
}
