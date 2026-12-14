//
// This source file is part of the My Heart Counts Android open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package edu.stanford.myheartcounts.promptedactions

import edu.stanford.myheartcounts.demographics.DemographicsEditor
import edu.stanford.myheartcounts.healthproviders.HealthProviderManager
import edu.stanford.myheartcounts.healthproviders.HealthProviderManagerState
import edu.stanford.myheartcounts.healthproviders.WearableProvidersAvailability
import edu.stanford.myheartcounts.study.StudyActivation
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import org.grovealliance.account.Account
import org.grovealliance.account.AccountDetails
import org.grovealliance.account.isIncomplete
import org.grovealliance.account.isVerified
import org.grovealliance.core.foundation.TimeProvider
import org.grovealliance.study.StudyManager
import java.time.Duration
import java.time.Instant

/**
 * The prompted actions and where the participant stands with each.
 */
interface PromptedActionsSource {

    /**
     * Every prompted action in display order, emitted again whenever a state or a rejection changes.
     */
    val actions: Flow<List<PromptedAction>>
}

/**
 * Default [PromptedActionsSource] implementation. Every action is unavailable until the
 * participant is enrolled and the study was activated on this device. Completing the demographics
 * follows whether the [demographicsEditor]'s form is complete, once the account's details are fully
 * read; verifying the email follows the [account]'s verified flag. Connecting a wearable is offered
 * for the first weeks after activation while [wearableProviders] are available, and completed once
 * the [healthProviderManager] has an active connection. Each action is marked rejected while the
 * [rejections] contain it.
 */
@Suppress("detekt:LongParameterList")
class PromptedActionsSourceImpl(
    private val account: Account,
    private val demographicsEditor: DemographicsEditor,
    private val studyManager: StudyManager,
    private val studyActivation: StudyActivation,
    private val rejections: PromptedActionRejections,
    private val wearableProviders: WearableProvidersAvailability,
    private val healthProviderManager: HealthProviderManager,
    private val timeProvider: TimeProvider,
) : PromptedActionsSource {

    private val wearableState = combine(
        wearableProviders.isEnabled,
        healthProviderManager.state,
    ) { isEnabled, state -> WearableState(isEnabled = isEnabled, manager = state) }

    override val actions: Flow<List<PromptedAction>> = combine(
        account.details,
        demographicsEditor.isComplete,
        studyManager.enrollments,
        studyActivation.activationDate,
        combine(rejections.rejected, wearableState, ::Pair),
    ) { details, isDemographicsComplete, enrollments, activationDate, (rejected, wearable) ->
        PromptedActionType.entries.map { type ->
            PromptedAction(
                type = type,
                state = if (enrollments.isNotEmpty() && activationDate != null) {
                    state(
                        type = type,
                        details = details,
                        isDemographicsComplete = isDemographicsComplete,
                        activationDate = activationDate,
                        wearable = wearable,
                    )
                } else {
                    PromptedActionState.Unavailable
                },
                isRejected = type in rejected,
            )
        }
    }

    private fun state(
        type: PromptedActionType,
        details: AccountDetails?,
        isDemographicsComplete: Boolean,
        activationDate: Instant,
        wearable: WearableState,
    ): PromptedActionState {
        details ?: return PromptedActionState.Unavailable
        return when (type) {
            PromptedActionType.CompleteDemographics -> when {
                details.isIncomplete -> PromptedActionState.Unavailable
                isDemographicsComplete -> PromptedActionState.Completed
                else -> PromptedActionState.Pending
            }
            PromptedActionType.ConnectWearable -> when {
                Duration.between(activationDate, timeProvider.nowInstant()) > CONNECT_WEARABLE_PERIOD ->
                    PromptedActionState.Unavailable
                !wearable.isEnabled || !wearable.manager.isLoaded -> PromptedActionState.Unavailable
                wearable.manager.hasActiveConnection -> PromptedActionState.Completed
                else -> PromptedActionState.Pending
            }
            PromptedActionType.VerifyAccountEmail ->
                if (details.isVerified) PromptedActionState.Completed else PromptedActionState.Pending
        }
    }

    private data class WearableState(
        val isEnabled: Boolean,
        val manager: HealthProviderManagerState,
    )

    private companion object {
        /**
         * How long after activation connecting a wearable is suggested.
         */
        val CONNECT_WEARABLE_PERIOD: Duration = Duration.ofDays(21)
    }
}
