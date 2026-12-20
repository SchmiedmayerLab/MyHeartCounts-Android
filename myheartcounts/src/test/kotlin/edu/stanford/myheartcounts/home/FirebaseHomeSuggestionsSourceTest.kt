//
// This source file is part of the My Heart Counts Android open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package edu.stanford.myheartcounts.home

import com.google.common.truth.Truth.assertThat
import edu.stanford.myheartcounts.dashboard.HeartHealthScoreFixtures
import edu.stanford.myheartcounts.firebase.MHCFirestoreImpl
import edu.stanford.myheartcounts.promptedactions.FakePromptedActionsSource
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.grovealliance.account.FakeAccount
import org.grovealliance.core.foundation.FakeTimeProvider
import org.grovealliance.firebase.FakeFirebaseAppConfiguration
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class FirebaseHomeSuggestionsSourceTest {
    private val account = FakeAccount()
    private val configuration = FakeFirebaseAppConfiguration()
    private val source = FirebaseHomeSuggestionsSource(
        account = account,
        firestore = MHCFirestoreImpl(
            account = account,
            firebaseAppConfiguration = configuration,
        ),
        timeProvider = FakeTimeProvider(),
        promptedActionsSource = FakePromptedActionsSource(),
    )

    @Test
    fun `there is no nudge while the account is not restored yet`() = runTest {
        // given
        configuration.setConfigured()

        // when
        val nudges = collectNudges()

        // then
        assertThat(nudges).containsExactly(null)
    }

    @Test
    fun `there is no nudge until the history of a signed-in participant is read`() = runTest {
        // given
        account.supplyUserDetails(details = HeartHealthScoreFixtures.account())

        // when
        val nudges = collectNudges()

        // then
        assertThat(nudges).containsExactly(null)
    }

    @Test
    fun `a history that cannot be read counts as no nudge and keeps following the account`() = runTest {
        // given
        configuration.setConfigured()
        account.supplyUserDetails(details = HeartHealthScoreFixtures.account())

        // when
        val nudges = collectNudges()
        account.removeUserDetails()
        runCurrent()

        // then
        assertThat(nudges).containsExactly(null)
    }

    private fun TestScope.collectNudges(): List<DailyNudge?> {
        val nudges = mutableListOf<DailyNudge?>()
        backgroundScope.launch { source.nudge.collect { nudges += it } }
        runCurrent()
        return nudges
    }
}
