//
// This source file is part of the My Heart Counts Android open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package edu.stanford.myheartcounts.featureflag

/**
 * A switch for app behaviour. [id] identifies the flag wherever its value is stored, and
 * [defaultValue] applies unless the flag was changed, which only the testing environment allows.
 */
enum class FeatureFlag(
    val id: String,
    val defaultValue: Boolean,
) {
    /**
     * Shortens onboarding to login, Health Connect access and enrollment, to reach the study quickly
     * when testing what comes after onboarding.
     */
    SimplifyOnboarding(
        id = "simplifyOnboarding",
        defaultValue = false,
    ),

    /**
     * Lets participants in the United Kingdom take part in the Imperial study variant, stored on the
     * default region's backend, instead of joining the launch waitlist.
     */
    UKStudyTesting(
        id = "ukStudyTesting",
        defaultValue = false,
    ),

    /**
     * Uploads health data as record-centric FHIR exchange Bundles and deletions as retractions,
     * instead of per-sample observations and deletion lists.
     */
    FhirExchangeUpload(
        id = "fhirExchangeUpload",
        defaultValue = false,
    ),

    /**
     * Asks a participant whose account records no signed consent version to sign the consent again
     * after onboarding, as it does when they signed an outdated version.
     */
    ConsentRenewalIfNeverSigned(
        id = "triggerConsentRenewalIfNeverSigned",
        defaultValue = true,
    ),
}
