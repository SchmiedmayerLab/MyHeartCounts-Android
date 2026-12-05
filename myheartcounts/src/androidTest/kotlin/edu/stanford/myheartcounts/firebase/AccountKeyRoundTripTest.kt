//
// This source file is part of the My Heart Counts Android open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package edu.stanford.myheartcounts.firebase

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import edu.stanford.myheartcounts.account.BiologicalSexAtBirthKey
import edu.stanford.myheartcounts.account.ChiNumberKey
import edu.stanford.myheartcounts.account.ComorbiditiesKey
import edu.stanford.myheartcounts.account.DateOfEnrollmentKey
import edu.stanford.myheartcounts.account.EthnicityUKKey
import edu.stanford.myheartcounts.account.HeightInCmKey
import edu.stanford.myheartcounts.account.NhsNumberKey
import edu.stanford.myheartcounts.account.PreferredNudgeNotificationTimeKey
import edu.stanford.myheartcounts.account.PreferredWorkoutTypesKey
import edu.stanford.myheartcounts.account.RaceEthnicityKey
import edu.stanford.myheartcounts.account.ReferralSourceKey
import edu.stanford.myheartcounts.account.UkPostcodeKey
import edu.stanford.myheartcounts.account.biologicalSexAtBirth
import edu.stanford.myheartcounts.account.chiNumber
import edu.stanford.myheartcounts.account.comorbidities
import edu.stanford.myheartcounts.account.dateOfEnrollment
import edu.stanford.myheartcounts.account.ethnicityUK
import edu.stanford.myheartcounts.account.heightInCm
import edu.stanford.myheartcounts.account.nhsNumber
import edu.stanford.myheartcounts.account.preferredNudgeNotificationTime
import edu.stanford.myheartcounts.account.preferredWorkoutTypes
import edu.stanford.myheartcounts.account.raceEthnicity
import edu.stanford.myheartcounts.account.referralSource
import edu.stanford.myheartcounts.account.ukPostcode
import edu.stanford.myheartcounts.model.demographics.BiologicalSex
import edu.stanford.myheartcounts.model.demographics.CHINumber
import edu.stanford.myheartcounts.model.demographics.Comorbidities
import edu.stanford.myheartcounts.model.demographics.EthnicityUK
import edu.stanford.myheartcounts.model.demographics.NHSNumber
import edu.stanford.myheartcounts.model.demographics.RaceEthnicity
import edu.stanford.myheartcounts.model.demographics.UKPostcode
import edu.stanford.myheartcounts.model.workout.NotificationTime
import edu.stanford.myheartcounts.model.workout.WorkoutType
import edu.stanford.myheartcounts.model.workout.WorkoutTypes
import kotlinx.coroutines.test.runTest
import org.grovealliance.account.AccountDetails
import org.grovealliance.account.AccountModifications
import org.junit.After
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.time.Instant

/**
 * Verifies that the account keys with non-trivial serializers survive a trip through Firestore, and
 * that they land under the identifiers the shared participant document uses.
 *
 * This is the check most likely to fail silently: "login works" passes while an individual key
 * quietly fails to encode, and nothing surfaces it until the study tries to analyze a column that is
 * empty for every Android participant.
 */
@RunWith(AndroidJUnit4::class)
class AccountKeyRoundTripTest {

    private val enrolledAt: Instant = Instant.parse("2026-02-03T09:30:00Z")

    @Before
    fun signIn() = runTest {
        assumeTrue("Needs -Pmhc.firebaseEmulatorHost", FirebaseTestSession.isEmulatorConfigured)
        FirebaseTestSession.initializeFirebase()
        FirebaseTestSession.signUpFreshParticipant()
    }

    @After
    fun signOut() = runTest {
        FirebaseTestSession.signOut()
    }

    @Test
    fun writesEveryAwkwardKeyToFirestoreUnderItsSharedIdentifier() = runTest {
        writeKeys()

        val document = FirebaseTestSession.rawUserDocument()

        // The identifiers are the cross-platform contract, so they are asserted literally rather
        // than through the key objects that produced them.
        assertThat(document.get("preferredWorkoutTypes")).isNotNull()
        assertThat(document.get("preferredNotificationTime")).isNotNull()
        assertThat(document.get("dateOfEnrollment")).isNotNull()
        assertThat(document.get("biologicalSexAtBirth")).isNotNull()
        assertThat(document.get("raceEthnicity")).isNotNull()
        assertThat(document.get("comorbidities")).isNotNull()
        assertThat(document.get("nhsNumber")).isNotNull()
        assertThat(document.get("referralSource")).isNotNull()
        assertThat(document.getDouble("heightInCM")).isEqualTo(HEIGHT_CM)

        // The identifier is `ukPostcode`, not `ukPostcodePrefix`.
        assertThat(document.get("ukPostcode")).isEqualTo(UK_POSTCODE.stringValue)
        assertThat(document.get("ethnicityUK")).isEqualTo("white")
        assertThat(document.get("chiNumber")).isEqualTo(CHI_NUMBER.stringValue)
        assertThat(document.contains("ukPostcodePrefix")).isFalse()

        // An Instant has to be a native Firestore timestamp, which is what every reader of the
        // document expects — a number here would decode as garbage elsewhere.
        assertThat(document.getTimestamp("dateOfEnrollment")?.toInstant()).isEqualTo(enrolledAt)
    }

    @Test
    fun readsEveryAwkwardKeyBackWithItsValueIntact() = runTest {
        writeKeys()

        // The write returns once Firestore accepted it, but the account only reflects it once the
        // snapshot listener delivers the document.
        val details = FirebaseTestSession.awaitDetails { it?.nhsNumber == NHS_NUMBER }
        requireNotNull(details)

        assertThat(details.preferredWorkoutTypes?.elements).containsExactlyElementsIn(WORKOUTS.elements)
        assertThat(details.preferredNudgeNotificationTime).isEqualTo(NOTIFICATION_TIME)
        assertThat(details.dateOfEnrollment).isEqualTo(enrolledAt)
        assertThat(details.biologicalSexAtBirth).isEqualTo(BiologicalSex.FEMALE)
        assertThat(details.raceEthnicity).isEqualTo(RACE_ETHNICITY)
        assertThat(details.comorbidities).isEqualTo(COMORBIDITIES)
        assertThat(details.nhsNumber).isEqualTo(NHS_NUMBER)
        assertThat(details.heightInCm).isEqualTo(HEIGHT_CM)
        assertThat(details.ukPostcode).isEqualTo(UK_POSTCODE)
        assertThat(details.ethnicityUK).isEqualTo(EthnicityUK.WHITE)
        assertThat(details.chiNumber).isEqualTo(CHI_NUMBER)
        assertThat(details.referralSource).isEqualTo(REFERRAL_SOURCE)
    }

    private suspend fun writeKeys() {
        val modified = AccountDetails()
        modified[PreferredWorkoutTypesKey::class] = WORKOUTS
        modified[PreferredNudgeNotificationTimeKey::class] = NOTIFICATION_TIME
        modified[DateOfEnrollmentKey::class] = enrolledAt
        modified[BiologicalSexAtBirthKey::class] = BiologicalSex.FEMALE
        modified[RaceEthnicityKey::class] = RACE_ETHNICITY
        modified[ComorbiditiesKey::class] = COMORBIDITIES
        modified[NhsNumberKey::class] = NHS_NUMBER
        modified[HeightInCmKey::class] = HEIGHT_CM
        modified[UkPostcodeKey::class] = UK_POSTCODE
        modified[EthnicityUKKey::class] = EthnicityUK.WHITE
        modified[ChiNumberKey::class] = CHI_NUMBER
        modified[ReferralSourceKey::class] = REFERRAL_SOURCE

        AccountModifications(modifiedDetails = modified)
            .mapCatching { FirebaseTestSession.accountService.updateAccountDetails(it).getOrThrow() }
            .getOrThrow()
    }

    private companion object {
        val WORKOUTS = WorkoutTypes(setOf(WorkoutType.entries.first(), WorkoutType.entries.last()))
        val NOTIFICATION_TIME = NotificationTime(hour = 19, minute = 30)
        val RACE_ETHNICITY = RaceEthnicity.NONE
        val COMORBIDITIES = Comorbidities(emptyMap())
        val NHS_NUMBER = NHSNumber("9434765919")
        const val HEIGHT_CM = 172.5
        val UK_POSTCODE = UKPostcode("SW1A 1AA")
        val CHI_NUMBER = CHINumber("1506901239")
        const val REFERRAL_SOURCE = "3"
    }
}
