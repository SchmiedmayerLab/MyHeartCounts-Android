//
// This source file is part of the My Heart Counts Android open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package edu.stanford.myheartcounts.testenvironment

import edu.stanford.myheartcounts.model.StudyVariant
import edu.stanford.myheartcounts.overrides.AppOverrides
import edu.stanford.myheartcounts.promptedactions.PromptedActionsFilter
import java.util.UUID

/**
 * The state a UI test starts the app in.
 *
 * @property resetExistingData Whether the participant signed in on the device is signed out and the
 * device's study state cleared first.
 * @property loginAndEnroll The participant to sign in (signing them up when they don't exist yet),
 * enroll and complete onboarding for, or `null` to leave sign-in and enrollment alone.
 * @property studyVariant The variant a new participant signs up for, `null` for Stanford. A
 * participant who exists already keeps the variant stored on their account.
 * @property supplyDemographics Whether the participant's demographics are filled in.
 * @property lastSignedConsentVersion The consent version recorded as signed, `null` for the version
 * of the study bundle's consent (unless the account has one already).
 * @property overrides The app overrides in effect while the test runs.
 */
data class TestEnvironmentConfig(
    val resetExistingData: Boolean,
    val loginAndEnroll: Credentials?,
    val studyVariant: StudyVariant?,
    val supplyDemographics: Boolean,
    val lastSignedConsentVersion: String?,
    val overrides: AppOverrides,
) {

    /**
     * A participant's sign-in credentials. The username is lower-cased, as Firebase stores it.
     */
    class Credentials(username: String, val password: String) {
        val username: String = username.lowercase()

        override fun equals(other: Any?): Boolean =
            other is Credentials && other.username == username && other.password == password

        override fun hashCode(): Int = 31 * username.hashCode() + password.hashCode()

        override fun toString(): String = "Credentials(username=$username)"

        companion object {
            /**
             * The study's long-lived test participant.
             */
            val DEFAULT = Credentials(username = "leland@stanford.edu", password = "StanfordRocks!")

            /**
             * A participant nobody else uses, created on first sign-in.
             */
            fun random(): Credentials {
                val token = UUID.randomUUID().toString().replace("-", "")
                return Credentials(
                    username = "${token.take(RANDOM_LENGTH)}@stanford.edu",
                    password = token.takeLast(RANDOM_LENGTH),
                )
            }

            private const val RANDOM_LENGTH = 12
        }
    }

    companion object {
        /**
         * Leaves the app as it is: no reset, no sign-in, no overrides.
         */
        val DISABLED = TestEnvironmentConfig(
            resetExistingData = false,
            loginAndEnroll = null,
            studyVariant = null,
            supplyDemographics = true,
            lastSignedConsentVersion = null,
            overrides = AppOverrides.NONE,
        )

        /**
         * A fresh, random participant, enrolled, with every prompted action hidden, the start state
         * of most UI tests.
         */
        fun enrolledParticipant() = DISABLED.copy(
            resetExistingData = true,
            loginAndEnroll = Credentials.random(),
            overrides = AppOverrides.NONE.copy(promptedActionsFilter = PromptedActionsFilter.Only(ids = emptySet())),
        )
    }
}
