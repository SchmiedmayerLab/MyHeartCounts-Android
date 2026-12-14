//
// This source file is part of the My Heart Counts Android open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package edu.stanford.myheartcounts.testenvironment

import android.content.pm.PackageManager
import android.os.ParcelFileDescriptor
import androidx.test.platform.app.InstrumentationRegistry
import edu.stanford.myheartcounts.account.DidOptInToTrialKey
import edu.stanford.myheartcounts.account.LastSignedConsentDateKey
import edu.stanford.myheartcounts.account.LastSignedConsentVersionKey
import edu.stanford.myheartcounts.account.PreferredNudgeNotificationTimeKey
import edu.stanford.myheartcounts.account.PreferredWorkoutTypesKey
import edu.stanford.myheartcounts.account.StudyVariantKey
import edu.stanford.myheartcounts.account.lastSignedConsentVersion
import edu.stanford.myheartcounts.account.studyVariant
import edu.stanford.myheartcounts.demographics.DemographicsCodec
import edu.stanford.myheartcounts.demographics.DemographicsResponse
import edu.stanford.myheartcounts.firebase.MHCFirebaseRegionInitializer
import edu.stanford.myheartcounts.model.Country
import edu.stanford.myheartcounts.model.StudyVariant
import edu.stanford.myheartcounts.model.demographics.BiologicalSex
import edu.stanford.myheartcounts.model.demographics.BloodType
import edu.stanford.myheartcounts.model.demographics.Comorbidities
import edu.stanford.myheartcounts.model.demographics.EducationStatusUS
import edu.stanford.myheartcounts.model.demographics.HouseholdIncomeUS
import edu.stanford.myheartcounts.model.demographics.LatinoStatusOption
import edu.stanford.myheartcounts.model.demographics.MHCGenderIdentity
import edu.stanford.myheartcounts.model.demographics.RaceEthnicity
import edu.stanford.myheartcounts.model.demographics.StageOfChangeOption
import edu.stanford.myheartcounts.model.demographics.USRegion
import edu.stanford.myheartcounts.model.workout.NotificationTime
import edu.stanford.myheartcounts.model.workout.WorkoutType
import edu.stanford.myheartcounts.model.workout.WorkoutTypes
import edu.stanford.myheartcounts.onboarding.OnboardingCompletion
import edu.stanford.myheartcounts.overrides.AppOverridesProvider
import edu.stanford.myheartcounts.overrides.ConfigurableAppOverridesProvider
import edu.stanford.myheartcounts.promptedactions.PromptedActionRejections
import edu.stanford.myheartcounts.standard.MHCStandard
import edu.stanford.myheartcounts.standard.consent.MHCConsentDocumentProvider
import edu.stanford.myheartcounts.study.MHCStudyBundleProvider
import edu.stanford.myheartcounts.study.StudyBundleOrigin
import edu.stanford.myheartcounts.study.StudyEnroller
import edu.stanford.myheartcounts.study.StudyTabSelection
import edu.stanford.myheartcounts.study.StudyVariantProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.grovealliance.account.Account
import org.grovealliance.account.AccountDetails
import org.grovealliance.account.AccountModifications
import org.grovealliance.account.AccountService
import org.grovealliance.account.NameKey
import org.grovealliance.account.PasswordKey
import org.grovealliance.account.PersonName
import org.grovealliance.account.UserIdKey
import org.grovealliance.account.UserIdPasswordCredential
import org.grovealliance.account.firebase.FirebaseAccountError
import org.grovealliance.account.observeIsSignedIn
import org.grovealliance.core.ApplicationModule
import org.grovealliance.core.requireDependency
import java.time.Instant
import java.time.LocalDate

/**
 * Brings the app into the state a [TestEnvironmentConfig] describes, through the app's own services,
 * before its UI is launched.
 *
 * Only meaningful against the Firebase emulator suite; see `FirebaseTestSession`.
 */
class TestEnvironmentSetup {

    private val account: Account get() = requireDependency()
    private val accountService: AccountService get() = requireDependency()
    private val overridesProvider: AppOverridesProvider get() = requireDependency()
    private val regionInitializer: MHCFirebaseRegionInitializer get() = requireDependency()
    private val onboardingCompletion: OnboardingCompletion get() = requireDependency()
    private val studyTabSelection: StudyTabSelection get() = requireDependency()
    private val rejections: PromptedActionRejections get() = requireDependency()
    private val variantProvider: StudyVariantProvider get() = requireDependency()
    private val studyBundleProvider: MHCStudyBundleProvider get() = requireDependency()
    private val studyEnroller: StudyEnroller get() = requireDependency()
    private val consentDocumentProvider: MHCConsentDocumentProvider get() = requireDependency()
    private val demographicsCodec: DemographicsCodec get() = requireDependency()
    private val standard: MHCStandard get() = requireDependency<ApplicationModule>().standard as MHCStandard

    /**
     * Sets the app up as [config] describes, failing if any step fails.
     */
    suspend fun setUp(config: TestEnvironmentConfig) = withContext(Dispatchers.Default) {
        (overridesProvider as ConfigurableAppOverridesProvider).set(overrides = config.overrides)
        // The backend has to be configured before anyone can be signed out of it.
        check(regionInitializer.initialize(country = Country(code = US, name = US))) { "Firebase could not be configured." }
        awaitSignInHandled()

        val credentials = config.loginAndEnroll
        val signedInUser = account.details.value?.takeIf { account.isSignedIn }?.get(UserIdKey::class)
        val isAnotherUser = credentials != null && signedInUser != null && signedInUser != credentials.username
        if (config.resetExistingData || isAnotherUser) signOut()
        if (config.resetExistingData) clearDeviceState(variant = config.studyVariant ?: StudyVariant.Stanford)

        if (credentials != null) {
            signInOrSignUp(credentials = credentials, variant = config.studyVariant ?: StudyVariant.Stanford)
            grantPermissions()
            reloadStudyBundle(origin = config.overrides.studyBundleOrigin)
            studyEnroller.enroll().getOrThrow()
            completeAccount(config = config)
            onboardingCompletion.markComplete()
        }
    }

    /**
     * Waits until the app has finished handling the current sign-in state, so a cleanup it still
     * owes cannot run after the setup has moved on.
     */
    private suspend fun awaitSignInHandled() = withTimeout(TIMEOUT_MILLIS) {
        combine(standard.handledSignInState, account.observeIsSignedIn()) { handled, isSignedIn -> handled == isSignedIn }
            .first { it }
    }

    private suspend fun signOut() {
        if (!account.isSignedIn) return
        accountService.logout().getOrThrow()
        withTimeout(TIMEOUT_MILLIS) { standard.handledSignInState.first { it == false } }
    }

    private fun clearDeviceState(variant: StudyVariant) {
        onboardingCompletion.reset()
        studyTabSelection.reset()
        rejections.clear()
        variantProvider.select(variant = variant)
    }

    /**
     * Signs [credentials] in, signing them up for [variant] when no such participant exists, and
     * makes the variant on their account the current one.
     */
    private suspend fun signInOrSignUp(credentials: TestEnvironmentConfig.Credentials, variant: StudyVariant) {
        if (!account.isSignedIn) {
            accountService.login(
                credential = UserIdPasswordCredential(userId = credentials.username, password = credentials.password),
            ).recoverCatching { failure ->
                if (failure !is FirebaseAccountError.InvalidCredentials && failure !is FirebaseAccountError.UserNotFound) {
                    throw failure
                }
                signUp(credentials = credentials, variant = variant)
            }.getOrThrow()
        }
        val details = awaitDetails { it != null }
        variantProvider.select(variant = details?.studyVariant ?: variant)
        // The app records the current variant on an account that has none.
        val stored = awaitDetails { it?.studyVariant != null }?.studyVariant
        variantProvider.select(variant = requireNotNull(stored))
        awaitSignInHandled()
    }

    private suspend fun signUp(credentials: TestEnvironmentConfig.Credentials, variant: StudyVariant) {
        val details = AccountDetails()
        details[UserIdKey::class] = credentials.username
        details[PasswordKey::class] = credentials.password
        details[NameKey::class] = PersonName(givenName = "Leland", familyName = "Stanford")
        details[StudyVariantKey::class] = variant
        accountService.signUp(signupDetails = details).getOrThrow()
    }

    /**
     * Reloads the study bundle from [origin]. A published bundle that cannot be downloaded leaves
     * the packaged one in use, as at any other time; a bundle the configuration names explicitly has
     * to load.
     */
    private suspend fun reloadStudyBundle(origin: StudyBundleOrigin) {
        val reloaded = studyBundleProvider.refresh()
        when (origin) {
            StudyBundleOrigin.Published -> studyBundleProvider.get().getOrThrow()
            StudyBundleOrigin.Packaged, is StudyBundleOrigin.Archive -> reloaded.getOrThrow()
        }
    }

    /**
     * Grants every Health Connect permission the app requests, and the notification permission, so
     * that no permission dialog covers the app.
     */
    private fun grantPermissions() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val packageName = instrumentation.targetContext.packageName
        val requested = instrumentation.targetContext.packageManager
            .getPackageInfo(packageName, PackageManager.GET_PERMISSIONS)
            .requestedPermissions
            .orEmpty()
            .filter { it.startsWith(HEALTH_PERMISSION_PREFIX) || it == NOTIFICATION_PERMISSION }
        requested.forEach { permission ->
            ParcelFileDescriptor.AutoCloseInputStream(
                instrumentation.uiAutomation.executeShellCommand("pm grant $packageName $permission"),
            ).use { it.readBytes() }
        }
    }

    /**
     * Fills in what onboarding records on the account: the signed consent, the trial opt-in, the
     * workout preferences and, unless turned off, the demographics.
     */
    private suspend fun completeAccount(config: TestEnvironmentConfig) {
        val current = requireNotNull(account.details.value)
        val details = AccountDetails()
        val consentVersion = config.lastSignedConsentVersion
        if (consentVersion != null) {
            details[LastSignedConsentVersionKey::class] = consentVersion
        } else if (current.lastSignedConsentVersion == null) {
            consentDocumentProvider.document().metadata.version?.let { version ->
                details[LastSignedConsentVersionKey::class] = version.toString()
                details[LastSignedConsentDateKey::class] = Instant.now()
            }
        }
        details[DidOptInToTrialKey::class] = true
        details[PreferredWorkoutTypesKey::class] = WorkoutTypes(elements = setOf(WorkoutType.WALK))
        details[PreferredNudgeNotificationTimeKey::class] = NotificationTime(hour = NUDGE_HOUR, minute = 0)
        accountService.updateAccountDetails(AccountModifications(modifiedDetails = details).getOrThrow()).getOrThrow()

        if (config.supplyDemographics) {
            val changes = demographicsCodec.changes(
                baseline = demographicsCodec.read(details = requireNotNull(account.details.value)),
                response = DEMOGRAPHICS,
            ).getOrThrow()
            accountService.updateAccountDetails(changes).getOrThrow()
        }
        awaitDetails { it?.get(DidOptInToTrialKey::class) == true }
    }

    private suspend fun awaitDetails(predicate: (AccountDetails?) -> Boolean): AccountDetails? =
        withTimeout(TIMEOUT_MILLIS) { account.details.first(predicate) }

    private companion object {
        const val US = "US"
        const val TIMEOUT_MILLIS = 30_000L
        const val NUDGE_HOUR = 9
        const val HEALTH_PERMISSION_PREFIX = "android.permission.health."
        const val NOTIFICATION_PERMISSION = "android.permission.POST_NOTIFICATIONS"
        const val HEIGHT_IN_CM = 186.0
        const val WEIGHT_IN_KG = 67.0

        /**
         * A complete set of United States demographics answers.
         */
        val DEMOGRAPHICS = DemographicsResponse.empty.copy(
            dateOfBirth = LocalDate.of(1824, 3, 9),
            genderIdentity = MHCGenderIdentity.MALE,
            biologicalSexAtBirth = BiologicalSex.MALE,
            bloodType = BloodType.A_POSITIVE,
            heightInCm = HEIGHT_IN_CM,
            weightInKg = WEIGHT_IN_KG,
            raceEthnicity = RaceEthnicity.WHITE,
            latinoStatus = LatinoStatusOption.NO,
            comorbidities = Comorbidities(entries = mapOf("heartFailure" to "")),
            usRegion = USRegion.DISTRICT_OF_COLUMBIA,
            householdIncomeUS = HouseholdIncomeUS.LESS_THAN_15K,
            educationUS = EducationStatusUS.DID_NOT_ATTEND_SCHOOL,
            stageOfChange = StageOfChangeOption.A,
            referralSource = "1",
        )
    }
}
