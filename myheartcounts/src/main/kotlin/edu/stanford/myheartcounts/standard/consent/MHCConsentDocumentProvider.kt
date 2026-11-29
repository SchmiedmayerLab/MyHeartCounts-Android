//
// This source file is part of the My Heart Counts Android open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package edu.stanford.myheartcounts.standard.consent

import edu.stanford.myheartcounts.study.MHCStudyBundleProvider
import edu.stanford.myheartcounts.study.StudyVariantProvider
import org.grovealliance.core.Module
import org.grovealliance.markdown.MarkdownDocument

/**
 * The consent document the study ships, as text for Grove's consent screen and as a parsed
 * [MarkdownDocument] for the PDF the participant's signed copy is rendered from.
 *
 * Both go through here so the screen and the record cannot end up showing different documents.
 */
class MHCConsentDocumentProvider(
    private val studyBundleProvider: MHCStudyBundleProvider,
) : Module {

    /**
     * The consent markdown in the [StudyVariantProvider.contentLocale], as Grove's consent
     * configuration consumes it.
     *
     * @throws IllegalArgumentException if the study bundle carries no consent document.
     */
    suspend fun text(): String {
        val consent = studyBundleProvider.get().getOrThrow().studyDefinition.metadata.consentFileRef
        val text = consent?.let { studyBundleProvider.resolve(fileRef = it).getOrThrow() }
        return requireNotNull(text) {
            "The study bundle carries no consent document."
        }
    }

    /**
     * The consent document parsed into frontmatter and blocks, with the interactive elements
     * extracted rather than left as literal markup.
     */
    suspend fun document(): MarkdownDocument =
        MarkdownDocument.process(
            text = text(),
            customElementNames = CONSENT_ELEMENT_NAMES,
        )

    companion object {

        /**
         * The consent element vocabulary.
         *
         * Grove keeps its own copy internal to `:consent` (`ConsentConstants.ELEMENT_NAMES`), so the
         * app cannot reference it; parsing with the same set is what makes the document this
         * produces identical to the one the consent screen rendered. Keep the two in step.
         */
        val CONSENT_ELEMENT_NAMES: Set<String> = setOf(
            TAG_TOGGLE, TAG_SELECT, TAG_SIGNATURE, TAG_OPTION, TAG_FOOTNOTE,
        )

        internal const val TAG_TOGGLE = "toggle"
        internal const val TAG_SELECT = "select"
        internal const val TAG_SIGNATURE = "signature"
        internal const val TAG_OPTION = "option"
        internal const val TAG_FOOTNOTE = "footnote"

        /**
         * The toggle recording whether the participant may be contacted about future studies.
         */
        internal const val ID_FUTURE_STUDIES = "future-studies"

        /**
         * The select recording whether the participant joins the short-term physical activity trial.
         */
        internal const val ID_TRIAL_OPT_IN = "short-term-physical-activity-trial"

        /**
         * The [ID_TRIAL_OPT_IN] option that opts the participant into the trial.
         */
        internal const val ID_TRIAL_YES = "short-term-physical-activity-trial-yes"
    }
}
