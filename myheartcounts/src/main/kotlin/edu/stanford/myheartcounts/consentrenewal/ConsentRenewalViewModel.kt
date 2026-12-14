//
// This source file is part of the My Heart Counts Android open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package edu.stanford.myheartcounts.consentrenewal

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import edu.stanford.myheartcounts.MHCStrings
import edu.stanford.myheartcounts.account.lastSignedConsentDate
import edu.stanford.myheartcounts.consentrenewal.ui.ConsentRenewalScreenContent
import edu.stanford.myheartcounts.onboarding.participantinformation.ParticipantInformation
import edu.stanford.myheartcounts.onboarding.participantinformation.ParticipantInformationSource
import edu.stanford.myheartcounts.standard.consent.MHCConsentHandler
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import org.grovealliance.account.Account
import org.grovealliance.consent.ConsentFormState
import org.grovealliance.consent.ConsentResponses
import org.grovealliance.core.logging.groveLogger
import org.grovealliance.ui.ActionSource
import org.grovealliance.ui.StringResource
import org.grovealliance.ui.mutableScaffoldState
import org.grovealliance.ui.showErrorToast

/**
 * Backs the consent renewal flow for consent [KEY_VERSION]: an explainer, the participant
 * information sheet when the study has one, then the consent. Once the participant signs, the form
 * is uploaded and recorded on their account, and the renewal is no longer pending. The flow cannot
 * be left otherwise: going back from the first page does nothing.
 */
@Suppress("detekt:LongParameterList")
class ConsentRenewalViewModel(
    savedStateHandle: SavedStateHandle,
    private val account: Account,
    private val participantInformationSource: ParticipantInformationSource,
    private val consentHandler: MHCConsentHandler,
    private val renewalProvider: ConsentRenewalProvider,
    private val mapper: ConsentRenewalMapper,
) : ViewModel() {

    private val logger by groveLogger()
    private val version: String? = savedStateHandle[KEY_VERSION]
    private val actionSink = ActionSource(::onAction).sink<ConsentRenewalAction>()
    private val scaffoldState = mutableScaffoldState(
        appBar = mapper.mapAppBar(
            step = ConsentRenewalStep.Explainer,
            isShareEnabled = false,
            actionSink = actionSink,
        ),
    )
    private val state = MutableStateFlow<ConsentRenewalScreenState>(ConsentRenewalScreenState.Loading)
    private var participantInformation: ParticipantInformation? = null
    private var consentForm: ConsentFormState? = null
    private var isSharing = false
    private var isSigning = false

    /**
     * The flow's content.
     */
    val screen = ConsentRenewalScreenContent(
        scaffoldState = scaffoldState.asScaffoldState(),
        state = state.asStateFlow(),
        onBack = { actionSink.push(ConsentRenewalAction.Back) },
    )

    init {
        viewModelScope.launch {
            participantInformation = participantInformationSource.participantInformation()
                .onFailure { logger.i { "No participant information sheet to show in the consent renewal." } }
                .getOrNull()
            show(step = ConsentRenewalStep.Explainer)
        }
    }

    private fun onAction(action: ConsentRenewalAction) {
        when (action) {
            ConsentRenewalAction.Continue -> currentStep()?.let { step -> next(step = step)?.let { show(step = it) } }
            ConsentRenewalAction.Back -> back()
            is ConsentRenewalAction.ConsentFormChanged -> onConsentFormChanged(state = action.state)
            ConsentRenewalAction.Share -> share()
        }
    }

    private fun currentStep(): ConsentRenewalStep? = (state.value as? ConsentRenewalScreenState.Content)?.step

    private fun next(step: ConsentRenewalStep): ConsentRenewalStep? = when (step) {
        ConsentRenewalStep.Explainer ->
            if (participantInformation != null) ConsentRenewalStep.ParticipantInformation else ConsentRenewalStep.Consent
        ConsentRenewalStep.ParticipantInformation -> ConsentRenewalStep.Consent
        ConsentRenewalStep.Consent -> null
    }

    private fun previous(step: ConsentRenewalStep): ConsentRenewalStep? = when (step) {
        ConsentRenewalStep.Explainer -> null
        ConsentRenewalStep.ParticipantInformation -> ConsentRenewalStep.Explainer
        ConsentRenewalStep.Consent ->
            if (participantInformation != null) ConsentRenewalStep.ParticipantInformation else ConsentRenewalStep.Explainer
    }

    private fun back() {
        if (isSigning) return
        val step = currentStep() ?: return
        previous(step = step)?.let { show(step = it) }
    }

    private fun show(step: ConsentRenewalStep) {
        if (step != ConsentRenewalStep.Consent) consentForm = null
        state.value = ConsentRenewalScreenState.Content(
            step = step,
            layout = mapper.map(
                step = step,
                input = ConsentRenewalInput(
                    lastSignedDate = account.details.value?.lastSignedConsentDate,
                    participantInformation = participantInformation,
                    onConsent = { responses -> sign(responses = responses) },
                    scope = viewModelScope,
                    actionSink = actionSink,
                ),
            ),
        )
        updateAppBar()
    }

    private fun updateAppBar() {
        val step = currentStep() ?: return
        scaffoldState.setAppBar(
            appBar = mapper.mapAppBar(
                step = step,
                isShareEnabled = consentForm?.isComplete == true && !isSharing,
                actionSink = actionSink,
            ),
        )
    }

    private fun onConsentFormChanged(state: ConsentFormState) {
        val wasComplete = consentForm?.isComplete
        consentForm = state
        if (wasComplete != state.isComplete) updateAppBar()
    }

    private fun share() {
        val responses = consentForm?.responses ?: return
        isSharing = true
        updateAppBar()
        viewModelScope.launch {
            consentHandler.share(responses = responses).onFailure {
                logger.e(it) { "Sharing the renewed consent form failed." }
                scaffoldState.showErrorToast(message = StringResource(MHCStrings.onboarding_consent_share_error))
            }
            isSharing = false
            updateAppBar()
        }
    }

    private suspend fun sign(responses: ConsentResponses) {
        isSigning = true
        consentHandler.upload(responses = responses)
            .onSuccess { version?.let { renewalProvider.markSigned(version = it) } }
            .onFailure {
                logger.e(it) { "Uploading the renewed consent failed; staying on the consent." }
                scaffoldState.showErrorToast(message = StringResource(MHCStrings.onboarding_consent_upload_error))
                // The form takes each signature once; a new page lets the participant sign again.
                show(step = ConsentRenewalStep.Consent)
            }
        isSigning = false
    }

    companion object {

        /**
         * The saved-state key of the consent version the flow renews.
         */
        const val KEY_VERSION = "version"
    }
}
