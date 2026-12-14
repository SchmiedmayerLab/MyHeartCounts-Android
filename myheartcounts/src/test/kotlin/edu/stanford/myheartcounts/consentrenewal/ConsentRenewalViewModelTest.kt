//
// This source file is part of the My Heart Counts Android open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package edu.stanford.myheartcounts.consentrenewal

import androidx.lifecycle.SavedStateHandle
import com.google.common.truth.Truth.assertThat
import edu.stanford.myheartcounts.onboarding.participantinformation.FakeParticipantInformationSource
import edu.stanford.myheartcounts.onboarding.participantinformation.ParticipantInformationFixtures
import edu.stanford.myheartcounts.standard.consent.FakeMHCConsentHandler
import edu.stanford.myheartcounts.ui.consent.ConsentLayout
import kotlinx.coroutines.test.runTest
import org.grovealliance.account.AccountDetails
import org.grovealliance.account.FakeAccount
import org.grovealliance.consent.ConsentResponses
import org.grovealliance.core.foundation.FakeTimeProvider
import org.grovealliance.markdown.MarkdownDocument
import org.grovealliance.onboarding.OnboardingLayout
import org.grovealliance.testing.concurrency.MainDispatcherRule
import org.junit.Before
import org.junit.Rule
import org.junit.Test

class ConsentRenewalViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()
    private val account = FakeAccount()
    private val participantInformationSource = FakeParticipantInformationSource()
    private val consentHandler = FakeMHCConsentHandler()
    private val renewalProvider = FakeConsentRenewalProvider()
    private val mapper = ConsentRenewalMapperImpl(timeProvider = FakeTimeProvider())

    @Before
    fun setup() {
        account.supplyUserDetails(details = AccountDetails())
    }

    @Test
    fun `starts with the explainer`() {
        // when
        val viewModel = viewModel()

        // then
        assertThat(viewModel.content().step).isEqualTo(ConsentRenewalStep.Explainer)
    }

    @Test
    fun `continues from the explainer to the consent when the study has no information sheet`() = runTest {
        // given
        val viewModel = viewModel()

        // when
        viewModel.continueFromExplainer()

        // then
        assertThat(viewModel.content().step).isEqualTo(ConsentRenewalStep.Consent)
    }

    @Test
    fun `shows the information sheet between the explainer and the consent`() = runTest {
        // given
        participantInformationSource.setParticipantInformation(result = Result.success(INFORMATION))
        val viewModel = viewModel()

        // when
        viewModel.continueFromExplainer()

        // then
        assertThat(viewModel.content().step).isEqualTo(ConsentRenewalStep.ParticipantInformation)
    }

    @Test
    fun `going back from the explainer stays on it`() {
        // given
        val viewModel = viewModel()

        // when
        viewModel.screen.onBack()

        // then
        assertThat(viewModel.content().step).isEqualTo(ConsentRenewalStep.Explainer)
    }

    @Test
    fun `going back from the consent returns to the explainer`() = runTest {
        // given
        val viewModel = viewModel()
        viewModel.continueFromExplainer()

        // when
        viewModel.screen.onBack()

        // then
        assertThat(viewModel.content().step).isEqualTo(ConsentRenewalStep.Explainer)
    }

    @Test
    fun `uploads the signed consent and marks its version signed`() = runTest {
        // given
        val viewModel = viewModel()
        viewModel.continueFromExplainer()

        // when
        viewModel.consent().onConsent(ConsentResponses.Empty)

        // then
        assertThat(consentHandler.uploads).containsExactly(ConsentResponses.Empty)
        assertThat(renewalProvider.signedVersions).containsExactly(VERSION)
    }

    @Test
    fun `lets the participant sign again after a failed upload`() = runTest {
        // given
        consentHandler.setUploadResult(result = Result.failure(IllegalStateException("offline")))
        val viewModel = viewModel()
        viewModel.continueFromExplainer()
        val signed = viewModel.consent()

        // when
        signed.onConsent(ConsentResponses.Empty)

        // then
        assertThat(renewalProvider.signedVersions).isEmpty()
        assertThat(viewModel.screen.scaffoldState.widgets.value.toast).isNotNull()
        assertThat(viewModel.content().step).isEqualTo(ConsentRenewalStep.Consent)
        assertThat(viewModel.consent().onConsent).isNotSameInstanceAs(signed.onConsent)
    }

    private fun viewModel() = ConsentRenewalViewModel(
        savedStateHandle = SavedStateHandle(mapOf(ConsentRenewalViewModel.KEY_VERSION to VERSION)),
        account = account,
        participantInformationSource = participantInformationSource,
        consentHandler = consentHandler,
        renewalProvider = renewalProvider,
        mapper = mapper,
    )

    private fun ConsentRenewalViewModel.content() = screen.state.value as ConsentRenewalScreenState.Content

    private fun ConsentRenewalViewModel.consent() = content().layout as ConsentLayout

    private suspend fun ConsentRenewalViewModel.continueFromExplainer() {
        val explainer = content().layout as OnboardingLayout
        requireNotNull(explainer.footer).primaryButton.action()
    }

    private companion object {
        const val VERSION = "0.2.0"
        val INFORMATION = ParticipantInformationFixtures.create(
            sheet = MarkdownDocument.process(text = "## Why are we doing this study?"),
        )
    }
}
