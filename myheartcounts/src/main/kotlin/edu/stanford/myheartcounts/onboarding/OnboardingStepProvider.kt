//
// This source file is part of the My Heart Counts Android open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

@file:Suppress("detekt:CyclomaticComplexMethod")

package edu.stanford.myheartcounts.onboarding

import edu.stanford.myheartcounts.account.hasWithdrawnFromStudy
import edu.stanford.myheartcounts.featureflag.FeatureFlag
import edu.stanford.myheartcounts.featureflag.FeatureFlags
import edu.stanford.myheartcounts.model.StudyVariant
import edu.stanford.myheartcounts.notification.NotificationPermissionHandler
import edu.stanford.myheartcounts.onboarding.eligibility.EligibilityVerdict
import edu.stanford.myheartcounts.standard.consent.MHCConsentSigning
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull
import org.grovealliance.account.Account
import org.grovealliance.account.AccountDetails
import org.grovealliance.account.isAnonymousUser
import org.grovealliance.account.isIncomplete
import kotlin.time.Duration.Companion.seconds

/**
 * The onboarding step graph: which step comes first, and which step follows or precedes a given one.
 * Branching (e.g. eligibility outcomes, skipping login when already signed in) is resolved here so the
 * rest of the flow stays unaware of step ordering.
 */
interface OnboardingStepProvider {

    /**
     * The step shown when the flow starts.
     */
    fun getInitialStep(): OnboardingStep

    /**
     * The step that follows [step] given the current [answers], or [step] itself when nothing follows
     * it, as for the final step and the steps that end the flow early.
     *
     * Leaving the account steps waits until the signed-in account's details have loaded, since
     * whether the participant withdrew earlier, and which consent version they signed, decide the
     * next step.
     */
    suspend fun getNext(step: OnboardingStep, answers: OnboardingAnswers): OnboardingStep

    /**
     * The step preceding [step], or [step] itself when it is the first step.
     */
    fun getPrevious(step: OnboardingStep): OnboardingStep
}

/**
 * Default [OnboardingStepProvider] implementation.
 */
class OnboardingStepProviderImpl(
    private val account: Account,
    private val notificationPermissionHandler: NotificationPermissionHandler,
    private val consentSigning: MHCConsentSigning,
    private val featureFlags: FeatureFlags,
) : OnboardingStepProvider {

    // Whether leaving the account steps last skipped the consent steps, because the participant had
    // already signed the current version; going back from HealthAccess then skips them too.
    private var skippedConsent = false

    private val isSimplified: Boolean get() = featureFlags.isEnabled(FeatureFlag.SimplifyOnboarding)

    // An anonymous account exists only to join a launch waitlist, so it must not skip the login step.
    private val isSignedIn: Boolean get() = account.details.value?.isAnonymousUser == false
    override fun getInitialStep(): OnboardingStep =
        if (isSimplified) OnboardingStep.Login else OnboardingStep.Welcome

    override suspend fun getNext(step: OnboardingStep, answers: OnboardingAnswers): OnboardingStep = when {
        isSimplified -> when (step) {
            OnboardingStep.FinalEnrollment -> OnboardingStep.FinalEnrollment
            OnboardingStep.HealthAccess -> OnboardingStep.FinalEnrollment
            OnboardingStep.Login -> afterAccount(next = OnboardingStep.HealthAccess)
            else -> OnboardingStep.HealthAccess
        }
        else -> nextStep(step = step, answers = answers)
    }

    private suspend fun nextStep(step: OnboardingStep, answers: OnboardingAnswers): OnboardingStep = when (step) {
        OnboardingStep.Welcome -> OnboardingStep.Eligibility
        OnboardingStep.Eligibility -> eligibilityNext(answers)
        OnboardingStep.Ineligible -> OnboardingStep.Ineligible
        OnboardingStep.CountryUnavailable -> OnboardingStep.CountryUnavailable
        OnboardingStep.UnableToLoadStudy -> OnboardingStep.StudyOverview
        OnboardingStep.StudyOverview -> afterStudyOverview()
        OnboardingStep.Login -> afterAccount(next = consentOrHealthAccess())
        OnboardingStep.ReactivateAccount -> consentOrHealthAccess()
        OnboardingStep.TrialComponent -> OnboardingStep.DataCollection
        OnboardingStep.DataCollection -> OnboardingStep.RisksAndBenefits
        OnboardingStep.RisksAndBenefits -> OnboardingStep.Comprehension
        OnboardingStep.Comprehension -> OnboardingStep.ParticipantInformation
        OnboardingStep.ParticipantInformation -> OnboardingStep.Consent
        OnboardingStep.Consent -> OnboardingStep.HealthAccess
        OnboardingStep.HealthAccess -> OnboardingStep.WorkoutPreference
        OnboardingStep.WorkoutPreference -> afterWorkoutPreference()
        OnboardingStep.Notifications -> OnboardingStep.Demographics
        OnboardingStep.Demographics -> OnboardingStep.FinalEnrollment
        OnboardingStep.FinalEnrollment -> OnboardingStep.FinalEnrollment
    }

    private fun eligibilityNext(answers: OnboardingAnswers): OnboardingStep = when (evaluate(answers)) {
        EligibilityVerdict.Eligible -> OnboardingStep.StudyOverview
        is EligibilityVerdict.CountryComingSoon,
        is EligibilityVerdict.CountryUnsupported,
        -> OnboardingStep.CountryUnavailable
        EligibilityVerdict.Ineligible -> OnboardingStep.Ineligible
    }

    /**
     * Evaluates the eligibility answers into an [EligibilityVerdict]: the participant must be of age,
     * able to understand English, not using a shared account, and in a supported country. When only
     * the country is unavailable, the verdict reflects whether it is coming soon or unsupported.
     * With [FeatureFlag.UKStudyTesting] enabled, the United Kingdom counts as supported.
     */
    private fun evaluate(answers: OnboardingAnswers): EligibilityVerdict {
        val criteriaPass = answers.isOfAge && answers.understandsEnglish == true && answers.usesSharedAccount == false
        val country = answers.country
        val isUKStudyTesting = country?.code == StudyVariant.Imperial.regionCode &&
            featureFlags.isEnabled(FeatureFlag.UKStudyTesting)
        return when {
            !criteriaPass -> EligibilityVerdict.Ineligible
            country == null -> EligibilityVerdict.Ineligible
            country.isEnabled || isUKStudyTesting -> EligibilityVerdict.Eligible
            country.isComingSoon -> EligibilityVerdict.CountryComingSoon(country)
            else -> EligibilityVerdict.CountryUnsupported(country)
        }
    }

    private suspend fun afterStudyOverview(): OnboardingStep =
        if (isSignedIn) afterAccount(next = consentOrHealthAccess()) else OnboardingStep.Login

    /**
     * The first consent step, or HealthAccess when the participant already signed the current
     * consent version.
     */
    private suspend fun consentOrHealthAccess(): OnboardingStep {
        awaitAccountDetails()
        skippedConsent = !consentSigning.isSigningRequired()
        return if (skippedConsent) OnboardingStep.HealthAccess else OnboardingStep.TrialComponent
    }

    /**
     * [next], unless the signed-in participant withdrew from the study earlier and has to decide
     * whether to reactivate their account first.
     */
    private suspend fun afterAccount(next: OnboardingStep): OnboardingStep =
        if (awaitAccountDetails()?.hasWithdrawnFromStudy == true) OnboardingStep.ReactivateAccount else next

    /**
     * The signed-in account's details once they have loaded, or whatever is known after
     * [ACCOUNT_DETAILS_TIMEOUT].
     */
    private suspend fun awaitAccountDetails(): AccountDetails? =
        withTimeoutOrNull(ACCOUNT_DETAILS_TIMEOUT) {
            account.details.first { it != null && !it.isAnonymousUser && !it.isIncomplete }
        } ?: account.details.value

    private fun afterWorkoutPreference(): OnboardingStep =
        if (notificationPermissionHandler.isGranted()) OnboardingStep.Demographics else OnboardingStep.Notifications

    override fun getPrevious(step: OnboardingStep): OnboardingStep = when {
        isSimplified -> when (step) {
            OnboardingStep.Login -> OnboardingStep.Login
            OnboardingStep.FinalEnrollment -> OnboardingStep.HealthAccess
            else -> OnboardingStep.Login
        }
        else -> previousStep(step = step)
    }

    private fun previousStep(step: OnboardingStep): OnboardingStep = when (step) {
        OnboardingStep.Welcome -> OnboardingStep.Welcome
        OnboardingStep.Eligibility -> OnboardingStep.Welcome
        OnboardingStep.Ineligible -> OnboardingStep.Eligibility
        OnboardingStep.CountryUnavailable -> OnboardingStep.Eligibility
        OnboardingStep.UnableToLoadStudy -> OnboardingStep.Eligibility
        OnboardingStep.StudyOverview -> OnboardingStep.Eligibility
        OnboardingStep.Login -> OnboardingStep.StudyOverview
        OnboardingStep.ReactivateAccount -> OnboardingStep.StudyOverview
        OnboardingStep.TrialComponent -> beforeTrialComponent()
        OnboardingStep.DataCollection -> OnboardingStep.TrialComponent
        OnboardingStep.RisksAndBenefits -> OnboardingStep.DataCollection
        OnboardingStep.Comprehension -> OnboardingStep.RisksAndBenefits
        OnboardingStep.ParticipantInformation -> OnboardingStep.Comprehension
        OnboardingStep.Consent -> OnboardingStep.ParticipantInformation
        OnboardingStep.HealthAccess -> if (skippedConsent) OnboardingStep.StudyOverview else OnboardingStep.Consent
        OnboardingStep.WorkoutPreference -> OnboardingStep.HealthAccess
        OnboardingStep.Notifications -> OnboardingStep.WorkoutPreference
        OnboardingStep.Demographics -> beforeDemographics()
        OnboardingStep.FinalEnrollment -> OnboardingStep.Demographics
    }

    private fun beforeTrialComponent(): OnboardingStep =
        if (isSignedIn) OnboardingStep.StudyOverview else OnboardingStep.Login

    private fun beforeDemographics(): OnboardingStep =
        if (notificationPermissionHandler.isGranted()) OnboardingStep.WorkoutPreference else OnboardingStep.Notifications

    private companion object {
        val ACCOUNT_DETAILS_TIMEOUT = 10.seconds
    }
}

/**
 * The ordered steps of the onboarding flow. Not every step is reached on every run; branches are
 * decided by the [OnboardingStepProvider].
 */
enum class OnboardingStep {
    Welcome,
    Eligibility,
    Ineligible,
    CountryUnavailable,
    UnableToLoadStudy,
    StudyOverview,
    Login,
    ReactivateAccount,
    TrialComponent,
    DataCollection,
    RisksAndBenefits,
    Comprehension,
    ParticipantInformation,
    Consent,
    HealthAccess,
    WorkoutPreference,
    Notifications,
    Demographics,
    FinalEnrollment,
}
