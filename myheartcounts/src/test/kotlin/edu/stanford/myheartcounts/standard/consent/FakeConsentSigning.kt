//
// This source file is part of the My Heart Counts Android open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package edu.stanford.myheartcounts.standard.consent

/**
 * A [MHCConsentSigning] whose answers are set directly; signing is required until told otherwise,
 * and the renewal requirement is undetermined.
 */
class FakeConsentSigning : MHCConsentSigning {
    private var isRequired = true
    private var renewalRequirement: ConsentRenewalRequirement = ConsentRenewalRequirement.Undetermined

    /**
     * Sets what [isSigningRequired] returns.
     */
    fun setSigningRequired(required: Boolean) {
        isRequired = required
    }

    /**
     * Sets what [renewalRequirement] returns.
     */
    fun setRenewalRequirement(requirement: ConsentRenewalRequirement) {
        renewalRequirement = requirement
    }

    override suspend fun isSigningRequired(): Boolean = isRequired

    override suspend fun renewalRequirement(): ConsentRenewalRequirement = renewalRequirement
}
