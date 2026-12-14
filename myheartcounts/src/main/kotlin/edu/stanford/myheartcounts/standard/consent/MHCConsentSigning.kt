//
// This source file is part of the My Heart Counts Android open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package edu.stanford.myheartcounts.standard.consent

import edu.stanford.myheartcounts.account.lastSignedConsentVersion
import org.grovealliance.account.Account
import org.grovealliance.account.isAnonymousUser
import org.grovealliance.account.isIncomplete
import org.grovealliance.foundation.SemanticVersion

/**
 * Decides whether the signed-in participant has to sign the study's consent document.
 */
interface MHCConsentSigning {

    /**
     * Whether the participant has to sign the current consent document: they never signed one, or
     * the current version supersedes theirs by a minor or major version. A patch version alone does
     * not require signing again.
     *
     * The participant's account details are read as they are now, so callers wait for them to load
     * first. When either version cannot be determined, signing is required.
     */
    suspend fun isSigningRequired(): Boolean

    /**
     * Whether a participant who completed onboarding has to sign the current consent document again.
     *
     * Unlike [isSigningRequired], it never guesses: when the account details are missing, incomplete
     * or anonymous, or the document or its version cannot be read, the result is
     * [ConsentRenewalRequirement.Undetermined]. A stored version that cannot be parsed counts as
     * never signed.
     */
    suspend fun renewalRequirement(): ConsentRenewalRequirement
}

/**
 * Whether a participant has to sign the current consent document again.
 */
sealed interface ConsentRenewalRequirement {

    /**
     * The participant signed the current version, or one that differs from it in the patch only.
     */
    data object NotRequired : ConsentRenewalRequirement

    /**
     * The participant has to sign [version] of the consent document, for [reason].
     */
    data class Required(
        val reason: Reason,
        val version: SemanticVersion,
    ) : ConsentRenewalRequirement

    /**
     * Whether signing is required could not be determined, for example while the account details
     * are still loading.
     */
    data object Undetermined : ConsentRenewalRequirement

    /**
     * Why a participant has to sign the consent document again.
     */
    enum class Reason {
        NeverSigned,
        OutdatedVersion,
    }
}

/**
 * [MHCConsentSigning] comparing the account's last signed version with the bundled consent document.
 */
class MHCConsentSigningImpl(
    private val account: Account,
    private val documentProvider: MHCConsentDocumentProvider,
) : MHCConsentSigning {

    override suspend fun isSigningRequired(): Boolean {
        val currentVersion = runCatching { documentProvider.document().metadata.version }.getOrNull() ?: return true
        val signedVersion = account.details.value?.lastSignedConsentVersion?.let { SemanticVersion(it) } ?: return true
        return supersedes(
            version = currentVersion,
            signedVersion = signedVersion,
        )
    }

    override suspend fun renewalRequirement(): ConsentRenewalRequirement {
        val details = account.details.value
        if (details == null || details.isIncomplete || details.isAnonymousUser) return ConsentRenewalRequirement.Undetermined
        val currentVersion = runCatching { documentProvider.document().metadata.version }.getOrNull()
            ?: return ConsentRenewalRequirement.Undetermined
        val signedVersion = details.lastSignedConsentVersion?.let { SemanticVersion(it) }
        return when {
            signedVersion == null -> ConsentRenewalRequirement.Required(
                reason = ConsentRenewalRequirement.Reason.NeverSigned,
                version = currentVersion,
            )
            supersedes(
                version = currentVersion,
                signedVersion = signedVersion,
            ) -> ConsentRenewalRequirement.Required(
                reason = ConsentRenewalRequirement.Reason.OutdatedVersion,
                version = currentVersion,
            )
            else -> ConsentRenewalRequirement.NotRequired
        }
    }

    /**
     * Whether [version] is greater than [signedVersion] in the major or minor component.
     */
    private fun supersedes(version: SemanticVersion, signedVersion: SemanticVersion): Boolean =
        version.major > signedVersion.major ||
            (version.major == signedVersion.major && version.minor > signedVersion.minor)
}
