//
// This source file is part of the My Heart Counts Android open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package edu.stanford.myheartcounts.privacy

/**
 * A [PrivacyPolicySource] returning the result set through [setPrivacyPolicy], and a failure until
 * then, counting its reads in [reads].
 */
class FakePrivacyPolicySource : PrivacyPolicySource {
    private var privacyPolicy: Result<PrivacyPolicy> = Result.failure(IllegalStateException("No privacy policy"))

    /**
     * How often the privacy policy was read.
     */
    var reads = 0
        private set

    override suspend fun privacyPolicy(): Result<PrivacyPolicy> {
        reads += 1
        return privacyPolicy
    }

    /**
     * Sets the result [privacyPolicy] returns.
     */
    fun setPrivacyPolicy(privacyPolicy: Result<PrivacyPolicy>) {
        this.privacyPolicy = privacyPolicy
    }
}
