//
// This source file is part of the My Heart Counts Android open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package edu.stanford.myheartcounts.onboarding.participantinformation

import org.grovealliance.markdown.MarkdownDocument

/**
 * Builds [ParticipantInformation] for tests.
 */
object ParticipantInformationFixtures {

    /**
     * A participant information sheet, empty unless given, without a privacy notice unless given.
     */
    fun create(
        sheet: MarkdownDocument = MarkdownDocument.process(text = ""),
        privacyNotice: MarkdownDocument? = null,
    ) = ParticipantInformation(
        sheet = sheet,
        privacyNotice = privacyNotice,
    )
}
