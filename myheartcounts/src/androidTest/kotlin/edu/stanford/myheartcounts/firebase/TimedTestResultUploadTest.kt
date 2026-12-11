//
// This source file is part of the My Heart Counts Android open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package edu.stanford.myheartcounts.firebase

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import edu.stanford.myheartcounts.timedtest.TimedTestDistanceMethod
import edu.stanford.myheartcounts.timedtest.TimedTestResult
import edu.stanford.myheartcounts.timedtest.TimedTestResultDecoder
import edu.stanford.myheartcounts.timedtest.TimedTestResultUploader
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.tasks.await
import org.grovealliance.core.requireDependency
import org.grovealliance.studydefinition.TimedWalkingTestConfiguration
import org.junit.After
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.time.Duration
import java.time.Instant
import java.util.UUID

@RunWith(AndroidJUnit4::class)
class TimedTestResultUploadTest {

    @Before
    fun setup(): Unit = runBlocking {
        assumeTrue("Needs Firebase emulator build flag", FirebaseTestSession.isEmulatorConfigured)
        FirebaseTestSession.initializeFirebase()
        FirebaseTestSession.signUpFreshParticipant()
    }

    @After
    fun teardown(): Unit = runBlocking {
        if (FirebaseTestSession.isEmulatorConfigured) FirebaseTestSession.signOut()
    }

    @Test
    fun uploadedResultReadsBackUnchanged(): Unit = runBlocking {
        // given
        val start = Instant.parse("2026-01-01T09:00:00Z")
        val result = TimedTestResult(
            id = UUID.randomUUID(),
            test = TimedWalkingTestConfiguration(
                duration = Duration.ofMinutes(6),
                kind = TimedWalkingTestConfiguration.Kind.WALKING,
            ),
            start = start,
            end = start.plus(Duration.ofMinutes(6)),
            steps = 624,
            distanceInMeters = 482.5,
            distanceMethod = TimedTestDistanceMethod.Steps,
        )

        // when
        requireDependency<TimedTestResultUploader>().upload(result = result).getOrThrow()

        // then
        val document = FirebaseTestSession.firestore
            .healthObservations(sampleTypeIdentifier = "MHCHealthObservationTimedWalkingTestResultIdentifier")
            .document(result.id.toString())
            .get()
            .await()
        assertThat(requireDependency<TimedTestResultDecoder>().decode(data = document.data.orEmpty())).isEqualTo(result)
    }
}
