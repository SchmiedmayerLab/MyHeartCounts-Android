//
// This source file is part of the My Heart Counts Android open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package edu.stanford.myheartcounts.promptedactions

import com.google.common.truth.Truth.assertThat
import edu.stanford.myheartcounts.demographics.FakeDemographicsEditor
import edu.stanford.myheartcounts.healthproviders.FakeHealthProviderManager
import edu.stanford.myheartcounts.healthproviders.FakeWearableProvidersAvailability
import edu.stanford.myheartcounts.healthproviders.HealthProvider
import edu.stanford.myheartcounts.healthproviders.HealthProviderConnection
import edu.stanford.myheartcounts.healthproviders.HealthProviderManagerState
import edu.stanford.myheartcounts.study.StudyActivationImpl
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.grovealliance.account.AccountDetails
import org.grovealliance.account.AccountKeys
import org.grovealliance.account.FakeAccount
import org.grovealliance.account.isIncomplete
import org.grovealliance.account.isVerified
import org.grovealliance.core.foundation.FakeTimeProvider
import org.grovealliance.storage.local.InMemoryKeyValueStorage
import org.grovealliance.study.FakeStudyManager
import org.grovealliance.study.fixtures.StudyEnrollmentFixtures
import org.junit.Test
import java.time.Duration

class PromptedActionsSourceTest {

    private val account = FakeAccount()
    private val demographicsEditor = FakeDemographicsEditor()
    private val studyManager = FakeStudyManager()
    private val timeProvider = FakeTimeProvider()
    private val studyActivation = StudyActivationImpl(
        storage = InMemoryKeyValueStorage(),
        timeProvider = timeProvider,
    )
    private val wearableProviders = FakeWearableProvidersAvailability()
    private val healthProviderManager = FakeHealthProviderManager()
    private val rejections = FakePromptedActionRejections()
    private val source = PromptedActionsSourceImpl(
        account = account,
        demographicsEditor = demographicsEditor,
        studyManager = studyManager,
        studyActivation = studyActivation,
        rejections = rejections,
        wearableProviders = wearableProviders,
        healthProviderManager = healthProviderManager,
        timeProvider = timeProvider,
    )

    @Test
    fun `offers nothing before the study was activated on this device`() = runTest {
        // given
        account.supplyUserDetails(details = details())
        studyManager.setEnrollments(enrollments = listOf(StudyEnrollmentFixtures.create()))

        // when
        val states = source.actions.first().map { it.state }

        // then
        assertThat(states).containsExactly(
            PromptedActionState.Unavailable,
            PromptedActionState.Unavailable,
            PromptedActionState.Unavailable,
        )
    }

    @Test
    fun `offers completing the demographics and verifying the email once active`() = runTest {
        // given
        activate()
        account.supplyUserDetails(details = details())

        // when
        val actions = source.actions.first()

        // then
        assertThat(actions).containsExactly(
            PromptedActionFixtures.create(type = PromptedActionType.CompleteDemographics),
            PromptedActionFixtures.create(type = PromptedActionType.ConnectWearable, state = PromptedActionState.Unavailable),
            PromptedActionFixtures.create(type = PromptedActionType.VerifyAccountEmail),
        ).inOrder()
    }

    @Test
    fun `reports completed demographics and a verified email as completed`() = runTest {
        // given
        activate()
        account.supplyUserDetails(details = details(isVerified = true))
        demographicsEditor.setComplete(isComplete = true)

        // when
        val states = source.actions.first().map { it.state }

        // then
        assertThat(states).containsExactly(
            PromptedActionState.Completed,
            PromptedActionState.Unavailable,
            PromptedActionState.Completed,
        ).inOrder()
    }

    @Test
    fun `offers no demographics until the account details are fully read`() = runTest {
        // given
        activate()
        account.supplyUserDetails(details = details().apply { isIncomplete = true })

        // when
        val demographics = source.actions.first().first()

        // then
        assertThat(demographics.state).isEqualTo(PromptedActionState.Unavailable)
    }

    @Test
    fun `marks rejected actions`() = runTest {
        // given
        activate()
        account.supplyUserDetails(details = details())

        // when
        rejections.reject(type = PromptedActionType.VerifyAccountEmail)

        // then
        assertThat(source.actions.first().map { it.isRejected }).containsExactly(false, false, true).inOrder()
    }

    @Test
    fun `follows the study being activated`() = runTest {
        // given
        studyManager.setEnrollments(enrollments = listOf(StudyEnrollmentFixtures.create()))
        account.supplyUserDetails(details = details())

        // when
        studyActivation.markActivated()

        // then
        assertThat(source.actions.first().map { it.state }).containsExactly(
            PromptedActionState.Pending,
            PromptedActionState.Unavailable,
            PromptedActionState.Pending,
        ).inOrder()
    }

    @Test
    fun `offers connecting a wearable once available and the connections were read`() = runTest {
        // given
        activate()
        account.supplyUserDetails(details = details())
        wearableProviders.isEnabled.value = true
        healthProviderManager.state.value = HealthProviderManagerState(connections = emptyList())

        // when
        val state = wearableState()

        // then
        assertThat(state).isEqualTo(PromptedActionState.Pending)
    }

    @Test
    fun `offers no wearable while it is unavailable`() = runTest {
        // given
        activate()
        account.supplyUserDetails(details = details())
        healthProviderManager.state.value = HealthProviderManagerState(connections = emptyList())

        // when
        val state = wearableState()

        // then
        assertThat(state).isEqualTo(PromptedActionState.Unavailable)
    }

    @Test
    fun `offers no wearable before the connections were read`() = runTest {
        // given
        activate()
        account.supplyUserDetails(details = details())
        wearableProviders.isEnabled.value = true

        // when
        val state = wearableState()

        // then
        assertThat(state).isEqualTo(PromptedActionState.Unavailable)
    }

    @Test
    fun `reports a connected wearable as completed`() = runTest {
        // given
        activate()
        account.supplyUserDetails(details = details())
        wearableProviders.isEnabled.value = true
        healthProviderManager.state.value = HealthProviderManagerState(
            connections = listOf(
                HealthProviderConnection(provider = HealthProvider.Oura, status = HealthProviderConnection.Status.Connected),
            ),
        )

        // when
        val state = wearableState()

        // then
        assertThat(state).isEqualTo(PromptedActionState.Completed)
    }

    @Test
    fun `stops suggesting a wearable three weeks after activation`() = runTest {
        // given
        activate()
        account.supplyUserDetails(details = details())
        wearableProviders.isEnabled.value = true
        healthProviderManager.state.value = HealthProviderManagerState(connections = emptyList())
        timeProvider.advanceBy(Duration.ofDays(22))

        // when
        val state = wearableState()

        // then
        assertThat(state).isEqualTo(PromptedActionState.Unavailable)
    }

    private suspend fun wearableState() =
        source.actions.first().single { it.type == PromptedActionType.ConnectWearable }.state

    private fun activate() {
        studyManager.setEnrollments(enrollments = listOf(StudyEnrollmentFixtures.create()))
        studyActivation.markActivated()
    }

    private fun details(isVerified: Boolean = false) = AccountDetails().apply {
        this[AccountKeys.accountId::class] = "account-id"
        this.isVerified = isVerified
    }
}
