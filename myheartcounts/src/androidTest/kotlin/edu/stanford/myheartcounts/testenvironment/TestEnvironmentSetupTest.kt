//
// This source file is part of the My Heart Counts Android open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package edu.stanford.myheartcounts.testenvironment

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import edu.stanford.myheartcounts.account.DidOptInToTrialKey
import edu.stanford.myheartcounts.account.lastSignedConsentVersion
import edu.stanford.myheartcounts.account.studyVariant
import edu.stanford.myheartcounts.firebase.FirebaseTestSession
import edu.stanford.myheartcounts.model.StudyVariant
import edu.stanford.myheartcounts.onboarding.OnboardingCompletion
import edu.stanford.myheartcounts.study.StudyVariantProvider
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import org.grovealliance.account.DateOfBirthKey
import org.grovealliance.account.UserIdKey
import org.grovealliance.account.accountId
import org.grovealliance.core.requireDependency
import org.grovealliance.study.StudyManager
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Exercises [TestEnvironmentSetup] against the Firebase emulator suite.
 */
@RunWith(AndroidJUnit4::class)
class TestEnvironmentSetupTest {

    private val setup = TestEnvironmentSetup()
    private val onboardingCompletion: OnboardingCompletion get() = requireDependency()
    private val studyManager: StudyManager get() = requireDependency()
    private val variantProvider: StudyVariantProvider get() = requireDependency()

    @Before
    fun requireEmulator() {
        assumeTrue("Needs -Pmhc.firebaseEmulatorHost", FirebaseTestSession.isEmulatorConfigured)
    }

    @Test
    fun enrollsANewParticipantAndCompletesTheirOnboarding() = runBlocking {
        // when
        setup.setUp(config = TestEnvironmentConfig.enrolledParticipant())

        // then
        val details = requireNotNull(FirebaseTestSession.account.details.value)
        assertThat(onboardingCompletion.isComplete).isTrue()
        assertThat(studyManager.studyEnrollments()).isNotEmpty()
        assertThat(details.lastSignedConsentVersion).isNotNull()
        assertThat(details[DidOptInToTrialKey::class]).isTrue()
        assertThat(details[DateOfBirthKey::class]).isNotNull()
        assertThat(details.studyVariant).isEqualTo(StudyVariant.Stanford)
    }

    @Test
    fun signsAnExistingParticipantInAgain() = runBlocking {
        // given
        val config = TestEnvironmentConfig.enrolledParticipant()
        setup.setUp(config = config)
        val accountId = FirebaseTestSession.account.details.value?.accountId

        // when
        setup.setUp(config = config)

        // then
        assertThat(FirebaseTestSession.account.details.value?.accountId).isEqualTo(accountId)
        assertThat(onboardingCompletion.isComplete).isTrue()
    }

    @Test
    fun keepsTheNewParticipantEnrolledAfterResettingAnEnrolledOne() = runBlocking {
        // given
        setup.setUp(config = TestEnvironmentConfig.enrolledParticipant())

        // when
        val next = TestEnvironmentConfig.enrolledParticipant()
        setup.setUp(config = next)
        // Long enough for a sign-out cleanup that ran late to have undone the setup.
        delay(timeMillis = SETTLE_MILLIS)

        // then
        assertThat(FirebaseTestSession.account.details.value?.get(UserIdKey::class))
            .isEqualTo(next.loginAndEnroll?.username)
        assertThat(onboardingCompletion.isComplete).isTrue()
        assertThat(studyManager.studyEnrollments()).isNotEmpty()
    }

    @Test
    fun switchesTheStudyVariantBetweenParticipants() = runBlocking {
        // given
        val variants = listOf(StudyVariant.Stanford, StudyVariant.Imperial, StudyVariant.Stanford)

        // when
        val enrolled = variants.map { variant ->
            setup.setUp(config = TestEnvironmentConfig.enrolledParticipant().copy(studyVariant = variant))
            variantProvider.currentVariant to FirebaseTestSession.account.details.value?.studyVariant
        }

        // then
        assertThat(enrolled).containsExactly(
            StudyVariant.Stanford to StudyVariant.Stanford,
            StudyVariant.Imperial to StudyVariant.Imperial,
            StudyVariant.Stanford to StudyVariant.Stanford,
        ).inOrder()
    }

    @Test
    fun leavesTheDemographicsOutWhenAsked() = runBlocking {
        // when
        setup.setUp(config = TestEnvironmentConfig.enrolledParticipant().copy(supplyDemographics = false))

        // then
        assertThat(FirebaseTestSession.account.details.value?.get(DateOfBirthKey::class)).isNull()
        assertThat(onboardingCompletion.isComplete).isTrue()
    }

    @Test
    fun recordsTheConsentVersionGiven() = runBlocking {
        // when
        setup.setUp(config = TestEnvironmentConfig.enrolledParticipant().copy(lastSignedConsentVersion = "0.1.0"))

        // then
        assertThat(FirebaseTestSession.account.details.value?.lastSignedConsentVersion).isEqualTo("0.1.0")
    }

    private companion object {
        const val SETTLE_MILLIS = 3_000L
    }
}
