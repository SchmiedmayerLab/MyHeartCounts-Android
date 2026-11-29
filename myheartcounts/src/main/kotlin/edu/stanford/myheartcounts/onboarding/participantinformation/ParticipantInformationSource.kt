//
// This source file is part of the My Heart Counts Android open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package edu.stanford.myheartcounts.onboarding.participantinformation

import edu.stanford.myheartcounts.privacy.PrivacyPolicy
import edu.stanford.myheartcounts.privacy.PrivacyPolicySource
import edu.stanford.myheartcounts.study.MHCStudyBundleProvider
import edu.stanford.myheartcounts.study.StudyBundleFiles
import org.grovealliance.markdown.MarkdownDocument

/**
 * Reads the study's participant information sheet, which participants read before the consent.
 */
interface ParticipantInformationSource {

    /**
     * The participant information sheet of the participant's study variant, with the variant's
     * privacy notice when it has one. Fails when the study bundle has no sheet or cannot be read.
     */
    suspend fun participantInformation(): Result<ParticipantInformation>
}

/**
 * A participant information sheet and the privacy notice shown after it.
 *
 * @property sheet the participant information sheet
 * @property privacyNotice the study's privacy notice, or null when it publishes its privacy policy
 * elsewhere
 */
data class ParticipantInformation(
    val sheet: MarkdownDocument,
    val privacyNotice: MarkdownDocument?,
)

/**
 * Default [ParticipantInformationSource] implementation.
 */
class ParticipantInformationSourceImpl(
    private val studyBundleProvider: MHCStudyBundleProvider,
    private val privacyPolicySource: PrivacyPolicySource,
) : ParticipantInformationSource {

    override suspend fun participantInformation(): Result<ParticipantInformation> =
        studyBundleProvider.resolve(fileRef = StudyBundleFiles.Consent.PARTICIPANT_INFORMATION).mapCatching { text ->
            ParticipantInformation(
                sheet = MarkdownDocument.process(
                    text = text ?: error("The study bundle has no participant information sheet"),
                ),
                privacyNotice = (privacyPolicySource.privacyPolicy().getOrNull() as? PrivacyPolicy.Notice)?.document,
            )
        }
}
