//
// This source file is part of the My Heart Counts Android open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package edu.stanford.myheartcounts.withdrawal

import com.google.common.truth.Truth.assertThat
import edu.stanford.myheartcounts.MHCStrings
import edu.stanford.myheartcounts.account.FakeStudyWithdrawal
import edu.stanford.myheartcounts.navigation.FakeNavigator
import edu.stanford.myheartcounts.standard.consent.FakeMHCConsentHandler
import kotlinx.coroutines.test.runTest
import org.grovealliance.consent.ConsentForm
import org.grovealliance.consent.ConsentResponses
import org.grovealliance.testing.concurrency.MainDispatcherRule
import org.grovealliance.ui.StringResource
import org.junit.Before
import org.junit.Rule
import org.junit.Test

class WithdrawalFormViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()
    private val source = FakeWithdrawalFormSource()
    private val consentHandler = FakeMHCConsentHandler()
    private val studyWithdrawal = FakeStudyWithdrawal()
    private val navigator = FakeNavigator()

    @Before
    fun setup() {
        source.setWithdrawalForm(result = Result.success(FORM))
    }

    @Test
    fun `shows the study's withdrawal form, signed with a destructive withdraw button`() {
        // when
        val viewModel = viewModel()

        // then
        assertThat(viewModel.content().layout.form).isEqualTo(
            ConsentForm(
                markdown = FORM,
                submitTitle = StringResource(MHCStrings.account_withdraw_button),
                isSubmitDestructive = true,
            ),
        )
    }

    @Test
    fun `offers to try again when the study has no withdrawal form`() {
        // given
        source.setWithdrawalForm(result = Result.success(null))

        // when
        val viewModel = viewModel()

        // then
        assertThat(viewModel.screen.state.value).isInstanceOf(WithdrawalFormScreenState.Error::class.java)
    }

    @Test
    fun `uploads the signed form, then withdraws the participant`() = runTest {
        // given
        val viewModel = viewModel()

        // when
        viewModel.content().layout.onSigned(ConsentResponses.Empty)

        // then
        assertThat(consentHandler.withdrawalForms).containsExactly(FORM)
        assertThat(studyWithdrawal.withdrawCount).isEqualTo(1)
    }

    @Test
    fun `does not withdraw when the signed form cannot be uploaded`() = runTest {
        // given
        consentHandler.setWithdrawalFormResult(result = Result.failure(IllegalStateException("offline")))
        val viewModel = viewModel()

        // when
        viewModel.content().layout.onSigned(ConsentResponses.Empty)

        // then
        assertThat(studyWithdrawal.withdrawCount).isEqualTo(0)
        assertThat(viewModel.screen.scaffoldState.widgets.value.toast).isNotNull()
    }

    @Test
    fun `lets the participant sign again after a failed withdrawal`() = runTest {
        // given
        studyWithdrawal.setResult(result = Result.failure(IllegalStateException("offline")))
        val viewModel = viewModel()
        val signed = viewModel.content().layout

        // when
        signed.onSigned(ConsentResponses.Empty)

        // then
        assertThat(viewModel.screen.scaffoldState.widgets.value.toast).isNotNull()
        assertThat(viewModel.content().layout.onSigned).isNotSameInstanceAs(signed.onSigned)
    }

    private fun viewModel() = WithdrawalFormViewModel(
        source = source,
        consentHandler = consentHandler,
        studyWithdrawal = studyWithdrawal,
        navigator = navigator,
    )

    private fun WithdrawalFormViewModel.content() = screen.state.value as WithdrawalFormScreenState.Content

    private companion object {
        const val FORM = "# Study Withdrawal Form"
    }
}
