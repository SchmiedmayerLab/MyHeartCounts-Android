//
// This source file is part of the My Heart Counts Android open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package edu.stanford.myheartcounts.withdrawal

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import edu.stanford.myheartcounts.MHCStrings
import edu.stanford.myheartcounts.account.StudyWithdrawal
import edu.stanford.myheartcounts.navigation.MHCRoute
import edu.stanford.myheartcounts.navigation.NavigationEvent
import edu.stanford.myheartcounts.navigation.Navigator
import edu.stanford.myheartcounts.standard.consent.MHCConsentHandler
import edu.stanford.myheartcounts.withdrawal.ui.WithdrawalFormLayout
import edu.stanford.myheartcounts.withdrawal.ui.WithdrawalFormScreenContent
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import org.grovealliance.consent.ConsentForm
import org.grovealliance.consent.ConsentResponses
import org.grovealliance.core.logging.groveLogger
import org.grovealliance.ui.AsyncTextButton
import org.grovealliance.ui.GroveErrorLayout
import org.grovealliance.ui.StringResource
import org.grovealliance.ui.groveAppBar
import org.grovealliance.ui.mutableScaffoldState
import org.grovealliance.ui.showErrorToast

/**
 * Backs the withdrawal form screen: loads the study's withdrawal form and, once the participant has
 * signed it, uploads it next to their consent forms and withdraws them from the study, which signs
 * them out. Leaving the screen before signing leaves the participant enrolled; it cannot be left
 * while the withdrawal runs.
 */
class WithdrawalFormViewModel(
    private val source: WithdrawalFormSource,
    private val consentHandler: MHCConsentHandler,
    private val studyWithdrawal: StudyWithdrawal,
    private val navigator: Navigator,
) : ViewModel() {

    private val logger by groveLogger()
    private val scaffoldState = mutableScaffoldState(
        appBar = groveAppBar {
            title(resId = MHCStrings.account_withdraw_confirm_title)
            back(onClick = ::close)
        },
    )
    private val state = MutableStateFlow<WithdrawalFormScreenState>(WithdrawalFormScreenState.Loading)
    private var isWithdrawing = false

    /**
     * The screen's content.
     */
    val screen = WithdrawalFormScreenContent(
        scaffoldState = scaffoldState.asScaffoldState(),
        state = state.asStateFlow(),
        onBack = ::close,
    )

    init {
        load()
    }

    private fun load() {
        state.value = WithdrawalFormScreenState.Loading
        viewModelScope.launch {
            state.value = source.withdrawalForm()
                .mapCatching { requireNotNull(it) { "The study bundle has no withdrawal form." } }
                .fold(
                    onSuccess = { markdown -> WithdrawalFormScreenState.Content(layout = layout(markdown = markdown)) },
                    onFailure = {
                        logger.e(it) { "Failed to load the withdrawal form." }
                        WithdrawalFormScreenState.Error(layout = errorLayout())
                    },
                )
        }
    }

    private fun layout(markdown: String) = WithdrawalFormLayout(
        form = ConsentForm(
            markdown = markdown,
            submitTitle = StringResource(MHCStrings.account_withdraw_button),
            isSubmitDestructive = true,
        ),
        onSigned = { responses -> withdraw(markdown = markdown, responses = responses) },
    )

    private suspend fun withdraw(markdown: String, responses: ConsentResponses) {
        isWithdrawing = true
        consentHandler.uploadWithdrawalForm(
            markdown = markdown,
            responses = responses,
        )
            .mapCatching { studyWithdrawal.withdraw().getOrThrow() }
            .onFailure {
                logger.e(it) { "Withdrawing with the signed form failed." }
                scaffoldState.showErrorToast(message = StringResource(MHCStrings.account_withdraw_failed_message))
                // The form takes each signature once; a fresh layout lets the participant sign again.
                state.value = WithdrawalFormScreenState.Content(layout = layout(markdown = markdown))
            }
        isWithdrawing = false
    }

    private fun close() {
        if (isWithdrawing) return
        navigator.push(event = NavigationEvent.Close(route = MHCRoute.WithdrawalForm))
    }

    private fun errorLayout() = GroveErrorLayout(
        title = StringResource(MHCStrings.withdrawal_form_error_title),
        message = StringResource(MHCStrings.withdrawal_form_error_message),
        primaryButton = AsyncTextButton(
            title = StringResource(MHCStrings.withdrawal_form_retry),
            action = ::load,
        ),
    )
}
