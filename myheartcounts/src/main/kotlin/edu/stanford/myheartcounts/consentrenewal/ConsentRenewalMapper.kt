//
// This source file is part of the My Heart Counts Android open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package edu.stanford.myheartcounts.consentrenewal

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Draw
import edu.stanford.myheartcounts.MHCStrings
import edu.stanford.myheartcounts.onboarding.participantinformation.ParticipantInformation
import edu.stanford.myheartcounts.ui.consent.ConsentLayout
import edu.stanford.myheartcounts.ui.participantinformation.ParticipantInformationLayout
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.grovealliance.consent.ConsentResponses
import org.grovealliance.core.foundation.TimeProvider
import org.grovealliance.onboarding.OnboardingActions
import org.grovealliance.onboarding.OnboardingInformation
import org.grovealliance.onboarding.OnboardingLayout
import org.grovealliance.onboarding.OnboardingTitle
import org.grovealliance.ui.ActionSink
import org.grovealliance.ui.AsyncTextButton
import org.grovealliance.ui.ComposableContent
import org.grovealliance.ui.GroveAppBar
import org.grovealliance.ui.GroveIconButton
import org.grovealliance.ui.ImageResource
import org.grovealliance.ui.StringResource
import org.grovealliance.ui.groveAppBar
import java.time.Instant
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale

/**
 * Builds the pages of the consent renewal flow and their app bars. Interactions are dispatched as
 * [ConsentRenewalAction]s.
 */
interface ConsentRenewalMapper {

    /**
     * The page of [step].
     */
    fun map(
        step: ConsentRenewalStep,
        input: ConsentRenewalInput,
    ): ComposableContent

    /**
     * The app bar of [step]. Going back is offered on every page but the first, and sharing on the
     * consent page, enabled while [isShareEnabled].
     */
    fun mapAppBar(
        step: ConsentRenewalStep,
        isShareEnabled: Boolean,
        actionSink: ActionSink<ConsentRenewalAction>,
    ): GroveAppBar
}

/**
 * What the consent renewal flow is built from.
 *
 * @param lastSignedDate when the participant last signed the consent, if known
 * @param participantInformation the participant information sheet, if the study has one
 * @param onConsent receives the participant's responses once they sign the consent; each consent
 *   page built takes one signature
 * @param scope the scope the flow's buttons run in
 * @param actionSink receives the flow's interactions
 */
data class ConsentRenewalInput(
    val lastSignedDate: Instant?,
    val participantInformation: ParticipantInformation?,
    val onConsent: suspend (ConsentResponses) -> Unit,
    val scope: CoroutineScope,
    val actionSink: ActionSink<ConsentRenewalAction>,
)

/**
 * Default [ConsentRenewalMapper] implementation, showing the last signing date with its time in the
 * zone of the [timeProvider].
 */
class ConsentRenewalMapperImpl(
    private val timeProvider: TimeProvider,
) : ConsentRenewalMapper {

    override fun map(
        step: ConsentRenewalStep,
        input: ConsentRenewalInput,
    ): ComposableContent = when (step) {
        ConsentRenewalStep.Explainer -> explainer(input = input)
        ConsentRenewalStep.ParticipantInformation -> participantInformation(input = input)
        ConsentRenewalStep.Consent -> ConsentLayout(
            onConsent = input.onConsent,
            onFormChanged = { input.actionSink.push(ConsentRenewalAction.ConsentFormChanged(state = it)) },
        )
    }

    override fun mapAppBar(
        step: ConsentRenewalStep,
        isShareEnabled: Boolean,
        actionSink: ActionSink<ConsentRenewalAction>,
    ): GroveAppBar = when (step) {
        ConsentRenewalStep.Explainer -> GroveAppBar.Empty
        ConsentRenewalStep.ParticipantInformation -> groveAppBar {
            back { actionSink.push(ConsentRenewalAction.Back) }
        }
        ConsentRenewalStep.Consent -> groveAppBar {
            title(MHCStrings.onboarding_consent_title)
            back { actionSink.push(ConsentRenewalAction.Back) }
            action(
                icon = GroveIconButton(
                    image = ImageResource(image = Icons.Default.Share),
                    enabled = isShareEnabled,
                    onClick = { actionSink.push(ConsentRenewalAction.Share) },
                ),
            )
        }
    }

    private fun explainer(input: ConsentRenewalInput) = OnboardingLayout(
        header = OnboardingTitle(
            icon = ImageResource(image = Icons.Outlined.Draw),
            title = StringResource(MHCStrings.consent_renewal_title),
            subtitle = input.lastSignedDate?.let { date ->
                StringResource(MHCStrings.consent_renewal_message_with_date, format(instant = date))
            } ?: StringResource(MHCStrings.consent_renewal_message),
        ),
        content = OnboardingInformation(areas = emptyList()),
        footer = continueActions(input = input),
    )

    private fun participantInformation(input: ConsentRenewalInput) = ParticipantInformationLayout(
        header = OnboardingTitle(
            icon = ImageResource(image = Icons.Outlined.Description),
            title = StringResource(MHCStrings.onboarding_participant_information_title),
        ),
        documents = MutableStateFlow(
            listOfNotNull(
                input.participantInformation?.sheet,
                input.participantInformation?.privacyNotice,
            ),
        ).asStateFlow(),
        footer = continueActions(input = input),
    )

    private fun continueActions(input: ConsentRenewalInput) = OnboardingActions(
        primaryButton = AsyncTextButton(
            title = StringResource(MHCStrings.onboarding_continue),
            coroutineScope = { input.scope },
            action = { input.actionSink.push(ConsentRenewalAction.Continue) },
        ),
    )

    private fun format(instant: Instant): String =
        DateTimeFormatter.ofLocalizedDateTime(FormatStyle.MEDIUM, FormatStyle.SHORT)
            .withLocale(Locale.getDefault())
            .withZone(timeProvider.currentZone())
            .format(instant)
}
