//
// This source file is part of the My Heart Counts Android open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package edu.stanford.myheartcounts.di

import edu.stanford.myheartcounts.onboarding.OnboardingCompletion
import edu.stanford.myheartcounts.onboarding.OnboardingCompletionImpl
import edu.stanford.myheartcounts.onboarding.OnboardingProgressTracker
import edu.stanford.myheartcounts.onboarding.OnboardingProgressTrackerImpl
import edu.stanford.myheartcounts.onboarding.OnboardingStepLayoutMapper
import edu.stanford.myheartcounts.onboarding.OnboardingStepLayoutMapperImpl
import edu.stanford.myheartcounts.onboarding.OnboardingStepProvider
import edu.stanford.myheartcounts.onboarding.OnboardingStepProviderImpl
import edu.stanford.myheartcounts.onboarding.comprehension.ConsentSurveyLayoutMapper
import edu.stanford.myheartcounts.onboarding.comprehension.ConsentSurveyLayoutMapperImpl
import edu.stanford.myheartcounts.onboarding.disclaimer.ConsentDisclaimerLayoutMapper
import edu.stanford.myheartcounts.onboarding.disclaimer.ConsentDisclaimerLayoutMapperImpl
import edu.stanford.myheartcounts.onboarding.eligibility.EligibilityLayoutMapper
import edu.stanford.myheartcounts.onboarding.eligibility.EligibilityLayoutMapperImpl
import edu.stanford.myheartcounts.onboarding.participantinformation.ParticipantInformationLayoutMapper
import edu.stanford.myheartcounts.onboarding.participantinformation.ParticipantInformationLayoutMapperImpl
import edu.stanford.myheartcounts.onboarding.participantinformation.ParticipantInformationSource
import edu.stanford.myheartcounts.onboarding.participantinformation.ParticipantInformationSourceImpl
import org.grovealliance.core.ConfigurationBuilder

/**
 * Registers onboarding: its completion, progress tracking, the step graph and the step layouts.
 */
fun ConfigurationBuilder.onboardingConfigurations() {
    singleton<OnboardingCompletion> {
        OnboardingCompletionImpl(storage = dependency())
    }
    factory<OnboardingProgressTracker> {
        OnboardingProgressTrackerImpl(
            account = dependency(),
            accountService = dependency(),
        )
    }

    factory<OnboardingStepProvider> {
        OnboardingStepProviderImpl(
            account = dependency(),
            notificationPermissionHandler = dependency(),
            consentSigning = dependency(),
            featureFlags = dependency(),
        )
    }
    factory<EligibilityLayoutMapper> { EligibilityLayoutMapperImpl() }
    factory<ConsentSurveyLayoutMapper> { ConsentSurveyLayoutMapperImpl() }
    factory<ParticipantInformationSource> {
        ParticipantInformationSourceImpl(
            studyBundleProvider = dependency(),
            privacyPolicySource = dependency(),
        )
    }
    factory<ParticipantInformationLayoutMapper> { ParticipantInformationLayoutMapperImpl() }
    factory<ConsentDisclaimerLayoutMapper> { ConsentDisclaimerLayoutMapperImpl() }
    factory<OnboardingStepLayoutMapper> {
        OnboardingStepLayoutMapperImpl(
            eligibilityLayoutMapper = dependency(),
            consentSurveyLayoutMapper = dependency(),
            participantInformationLayoutMapper = dependency(),
            consentDisclaimerLayoutMapper = dependency(),
        )
    }
}
