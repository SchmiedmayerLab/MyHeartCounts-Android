//
// This source file is part of the My Heart Counts Android open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

@file:Suppress("detekt:CyclomaticComplexMethod")

package edu.stanford.myheartcounts.onboarding

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.CompareArrows
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Favorite
import androidx.compose.material.icons.outlined.HealthAndSafety
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.outlined.MonitorHeart
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.outlined.Watch
import androidx.compose.ui.graphics.vector.ImageVector
import edu.stanford.myheartcounts.MHCStrings
import edu.stanford.myheartcounts.MHCVariantStrings
import edu.stanford.myheartcounts.onboarding.comprehension.ConsentSurveyLayoutMapper
import edu.stanford.myheartcounts.onboarding.disclaimer.ConsentDisclaimerLayoutMapper
import edu.stanford.myheartcounts.onboarding.eligibility.CountrySelectionSheet
import edu.stanford.myheartcounts.onboarding.eligibility.EligibilityLayoutMapper
import edu.stanford.myheartcounts.onboarding.eligibility.EmailField
import edu.stanford.myheartcounts.onboarding.eligibility.IneligibleContent
import edu.stanford.myheartcounts.onboarding.participantinformation.ParticipantInformationLayoutMapper
import edu.stanford.myheartcounts.ui.ExternalLink
import edu.stanford.myheartcounts.ui.FootnoteLink
import edu.stanford.myheartcounts.ui.consent.ConsentLayout
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import org.grovealliance.health.HealthConnectAvailability
import org.grovealliance.onboarding.OnboardingActions
import org.grovealliance.onboarding.OnboardingArea
import org.grovealliance.onboarding.OnboardingInformation
import org.grovealliance.onboarding.OnboardingLayout
import org.grovealliance.onboarding.OnboardingTitle
import org.grovealliance.ui.ActionSink
import org.grovealliance.ui.AsyncTextButton
import org.grovealliance.ui.ComposableContent
import org.grovealliance.ui.GroveErrorLayout
import org.grovealliance.ui.ImageResource
import org.grovealliance.ui.StringResource
import org.grovealliance.ui.theme.Colors

/**
 * Builds the [ComposableContent] for an [OnboardingStep]. Button interactions are dispatched to
 * the supplied [ActionSink] instead of being handled inline, keeping the produced layout free of
 * navigation and presentation concerns.
 */
interface OnboardingStepLayoutMapper {
    fun map(input: OnboardingStepInput): ComposableContent

    /**
     * Builds the country picker from the countries supplied in [input]. Selection and dismissal are
     * dispatched to the input's [ActionSink].
     */
    fun countrySelectionSheet(input: OnboardingStepInput): CountrySelectionSheet
}

/**
 * Default [OnboardingStepLayoutMapper] implementation.
 */
class OnboardingStepLayoutMapperImpl(
    private val eligibilityLayoutMapper: EligibilityLayoutMapper,
    private val consentSurveyLayoutMapper: ConsentSurveyLayoutMapper,
    private val participantInformationLayoutMapper: ParticipantInformationLayoutMapper,
    private val consentDisclaimerLayoutMapper: ConsentDisclaimerLayoutMapper,
) : OnboardingStepLayoutMapper {

    override fun map(input: OnboardingStepInput): ComposableContent = when (input.step) {
        OnboardingStep.Welcome -> welcome(input)
        OnboardingStep.Eligibility -> eligibilityLayoutMapper.map(input)
        OnboardingStep.Ineligible -> ineligible(input)
        OnboardingStep.CountryUnavailable -> countryUnavailable(input)
        OnboardingStep.UnableToLoadStudy -> unableToLoadStudy(input)
        OnboardingStep.StudyOverview,
        OnboardingStep.TrialComponent,
        OnboardingStep.DataCollection,
        OnboardingStep.RisksAndBenefits,
        -> consentDisclaimerLayoutMapper.map(input)

        OnboardingStep.Login -> LoginStep(
            onSuccess = { input.push(OnboardingAction.Next) },
            onDismiss = { input.push(OnboardingAction.Previous) },
            footer = FootnoteLink(
                text = StringResource(MHCStrings.onboarding_login_privacy_policy),
                onClicked = { input.push(OnboardingAction.OpenPrivacyPolicy) },
            ),
        )

        OnboardingStep.ReactivateAccount -> reactivateAccount(input)

        OnboardingStep.Comprehension -> consentSurveyLayoutMapper.map(input)
        OnboardingStep.ParticipantInformation -> participantInformationLayoutMapper.map(input)
        OnboardingStep.Consent -> ConsentLayout(
            onConsent = { responses ->
                val answers = input.answers.value.copy(consentResponses = responses)
                input.push(OnboardingAction.OnboardingAnswersChanged(answers = answers))
                input.advance(input.step)
            },
            onFormChanged = { input.push(OnboardingAction.ConsentFormChanged(state = it)) },
        )

        OnboardingStep.HealthAccess -> healthAccessStep(input)
        OnboardingStep.WorkoutPreference -> WorkoutPreferenceStep(
            onDismiss = { input.push(OnboardingAction.Previous) },
            onSaved = { input.push(OnboardingAction.Next) },
        )
        OnboardingStep.Notifications -> notificationStep(input = input)
        OnboardingStep.Demographics -> demographicsStep(input = input)
        OnboardingStep.FinalEnrollment -> finalEnrollment(input)
    }

    private fun welcome(input: OnboardingStepInput) = OnboardingLayout(
        header = OnboardingTitle(
            title = StringResource(MHCStrings.onboarding_welcome_title),
            subtitle = StringResource(MHCStrings.onboarding_welcome_subtitle),
        ),
        content = OnboardingInformation(
            areas = listOf(
                OnboardingArea(
                    icon = ImageResource(image = Icons.Outlined.Lightbulb),
                    title = null,
                    description = MHCVariantStrings.onboarding_welcome_area_involvement,
                ),
                OnboardingArea(
                    icon = ImageResource(image = Icons.Outlined.AutoAwesome),
                    title = null,
                    description = StringResource(MHCStrings.onboarding_welcome_area_redesign),
                ),
                OnboardingArea(
                    icon = ImageResource(image = Icons.Outlined.Watch),
                    title = null,
                    description = StringResource(MHCStrings.onboarding_welcome_area_online),
                ),
            ),
        ),
        footer = OnboardingActions(
            primaryButton = AsyncTextButton(
                title = StringResource(MHCStrings.onboarding_continue),
                action = { input.push(OnboardingAction.Next) },
            ),
        ),
    )

    private fun ineligible(input: OnboardingStepInput) = OnboardingLayout(
        header = OnboardingTitle(
            title = StringResource(MHCStrings.eligibility_ineligible_title),
            subtitle = StringResource(MHCStrings.eligibility_ineligible_subtitle),
            customSubtitle = IneligibleContent(
                email = null,
                actionButton = null,
                link = studyWebsiteLink(input),
            ),
        ),
        content = OnboardingInformation(areas = emptyList()),
        wrapInScrollView = false,
        footer = null,
    )

    private fun countryUnavailable(input: OnboardingStepInput): ComposableContent {
        val country = input.answers.value.country
        val title = if (country?.isComingSoon == true) {
            MHCStrings.eligibility_region_coming_soon_title
        } else {
            MHCStrings.eligibility_region_unsupported_title
        }
        return OnboardingLayout(
            header = OnboardingTitle(
                icon = ImageResource(image = Icons.Outlined.Language),
                title = StringResource(title),
                subtitle = StringResource(
                    MHCStrings.eligibility_region_unavailable_description,
                    country?.name.orEmpty(),
                ),
                customSubtitle = IneligibleContent(
                    email = EmailField(
                        value = input.waitlistEmail,
                        placeholder = StringResource(MHCStrings.eligibility_region_notify_email_hint),
                        onValueChange = { input.push(OnboardingAction.WaitlistEmailChanged(it)) },
                    ),
                    actionButton = AsyncTextButton(
                        title = StringResource(MHCStrings.eligibility_region_notify_button),
                        action = { input.advance(input.step) },
                    ),
                    link = studyWebsiteLink(input),
                ),
            ),
            content = OnboardingInformation(areas = emptyList()),
            footer = null,
        )
    }

    private fun unableToLoadStudy(input: OnboardingStepInput) = GroveErrorLayout(
        title = StringResource(
            when (input.studyLoadFailure) {
                OnboardingStepInput.StudyLoadFailure.Study -> MHCStrings.onboarding_study_load_study_title
                else -> MHCStrings.onboarding_study_load_backend_title
            },
        ),
        message = StringResource(
            when (input.studyLoadFailure) {
                OnboardingStepInput.StudyLoadFailure.Study -> MHCStrings.onboarding_study_load_study_message
                else -> MHCStrings.onboarding_study_load_backend_message
            },
        ),
        primaryButton = AsyncTextButton(
            title = StringResource(MHCStrings.onboarding_study_load_retry),
            coroutineScope = { input.scope },
            action = { input.advance(input.step) },
        ),
        secondaryButton = AsyncTextButton(
            title = StringResource(MHCStrings.onboarding_study_load_check_for_update),
            containerColor = { Colors.transparent },
            textColor = { Colors.primary },
            action = { input.push(OnboardingAction.CheckForAppUpdate) },
        ),
    )

    private fun studyWebsiteLink(input: OnboardingStepInput) = ExternalLink(
        text = StringResource(MHCStrings.eligibility_learn_more),
        onClicked = { input.push(OnboardingAction.OpenStudyWebsite) },
    )

    private fun finalEnrollment(input: OnboardingStepInput) = OnboardingLayout(
        header = OnboardingTitle(
            title = StringResource(MHCStrings.onboarding_final_enrollment_title),
            subtitle = StringResource(MHCStrings.onboarding_final_enrollment_subtitle),
        ),
        content = OnboardingInformation(
            areas = listOfNotNull(
                OnboardingArea(
                    icon = ImageResource(image = Icons.Outlined.CalendarMonth),
                    title = null,
                    description = StringResource(MHCStrings.onboarding_final_enrollment_area_activities),
                ),
                OnboardingArea(
                    icon = ImageResource(image = Icons.Outlined.Timer),
                    title = null,
                    description = StringResource(MHCStrings.onboarding_final_enrollment_area_tasks),
                ),
                OnboardingArea(
                    icon = ImageResource(image = Icons.Outlined.MonitorHeart),
                    title = null,
                    description = StringResource(MHCStrings.onboarding_final_enrollment_area_collection),
                ),
                OnboardingArea(
                    icon = ImageResource(image = Icons.AutoMirrored.Outlined.CompareArrows),
                    title = null,
                    description = StringResource(MHCStrings.onboarding_final_enrollment_area_trial),
                ).takeIf { input.answers.value.optedIntoTrial },
                OnboardingArea(
                    icon = ImageResource(image = Icons.Outlined.Favorite),
                    title = null,
                    description = StringResource(MHCStrings.onboarding_final_enrollment_area_contribution),
                ),
            ),
        ),
        footer = OnboardingActions(
            primaryButton = AsyncTextButton(
                title = StringResource(MHCStrings.onboarding_start),
                coroutineScope = { input.scope },
                action = { input.advance(input.step) },
            ),
        ),
    )

    private fun infoStep(
        input: OnboardingStepInput,
        icon: ImageVector,
        @StringRes title: Int,
        @StringRes subtitle: Int,
        @StringRes learnMore: Int? = null,
        @StringRes primaryText: Int = MHCStrings.onboarding_continue,
    ): OnboardingLayout = OnboardingLayout(
        header = OnboardingTitle(
            icon = ImageResource(image = icon),
            title = StringResource(title),
            subtitle = StringResource(subtitle),
        ),
        content = OnboardingInformation(areas = emptyList()),
        footer = OnboardingActions(
            primaryButton = AsyncTextButton(
                title = StringResource(primaryText),
                coroutineScope = { input.scope },
                action = { input.advance(input.step) },
            ),
            secondaryButton = learnMore?.let { content ->
                AsyncTextButton(
                    title = StringResource(MHCStrings.onboarding_learn_more),
                    containerColor = { Colors.transparent },
                    textColor = { Colors.primary },
                    action = {
                        input.push(
                            OnboardingAction.ShowLearnMore(title = StringResource(title), content = StringResource(content)),
                        )
                    },
                )
            },
        ),
    )

    /**
     * Asks for Health Connect access on Continue. While Health Connect must be installed or updated
     * first, the step offers that instead, and lets the participant skip.
     */
    private fun healthAccessStep(input: OnboardingStepInput): OnboardingLayout =
        if (input.healthConnectAvailability == HealthConnectAvailability.UpdateRequired) {
            OnboardingLayout(
                header = OnboardingTitle(
                    icon = ImageResource(image = Icons.Outlined.HealthAndSafety),
                    title = StringResource(MHCStrings.onboarding_health_access_title),
                    subtitle = StringResource(MHCStrings.onboarding_health_access_install_subtitle),
                ),
                content = OnboardingInformation(areas = emptyList()),
                footer = OnboardingActions(
                    primaryButton = AsyncTextButton(
                        title = StringResource(MHCStrings.onboarding_health_access_install),
                        action = { input.push(OnboardingAction.HealthConnectInstallRequested) },
                    ),
                    secondaryButton = AsyncTextButton(
                        title = StringResource(MHCStrings.onboarding_skip),
                        containerColor = { Colors.transparent },
                        textColor = { Colors.primary },
                        action = { input.push(OnboardingAction.Skipped) },
                    ),
                ),
            )
        } else {
            infoStep(
                input = input,
                icon = Icons.Outlined.HealthAndSafety,
                title = MHCStrings.onboarding_health_access_title,
                subtitle = MHCStrings.onboarding_health_access_subtitle,
                learnMore = MHCStrings.onboarding_health_access_learn_more,
            )
        }

    /**
     * Asks a participant who withdrew from the study earlier whether to reactivate their account.
     * Reactivating continues the flow; declining signs them out.
     */
    private fun reactivateAccount(input: OnboardingStepInput): OnboardingLayout = OnboardingLayout(
        header = OnboardingTitle(
            icon = ImageResource(image = Icons.Outlined.AccountCircle),
            title = StringResource(MHCStrings.onboarding_reactivate_title),
            subtitle = StringResource(MHCStrings.onboarding_reactivate_subtitle),
        ),
        content = OnboardingInformation(areas = emptyList()),
        footer = OnboardingActions(
            primaryButton = AsyncTextButton(
                title = StringResource(MHCStrings.onboarding_reactivate_confirm),
                coroutineScope = { input.scope },
                action = { input.advance(input.step) },
            ),
            secondaryButton = AsyncTextButton(
                title = StringResource(MHCStrings.onboarding_reactivate_decline),
                containerColor = { Colors.transparent },
                textColor = { Colors.primary },
                action = { input.push(OnboardingAction.ReactivationDeclined) },
            ),
        ),
    )

    private fun notificationStep(
        input: OnboardingStepInput,
    ): OnboardingLayout = OnboardingLayout(
        header = OnboardingTitle(
            icon = ImageResource(image = Icons.Outlined.Notifications),
            title = StringResource(MHCStrings.onboarding_notifications_title),
            subtitle = StringResource(MHCStrings.onboarding_notifications_subtitle),
        ),
        content = OnboardingInformation(areas = emptyList()),
        footer = OnboardingActions(
            primaryButton = AsyncTextButton(
                title = StringResource(MHCStrings.onboarding_notifications_title),
                coroutineScope = { input.scope },
                action = { input.push(action = OnboardingAction.NotificationPermissionRequested) },
            ),
            secondaryButton = AsyncTextButton(
                title = StringResource(MHCStrings.onboarding_skip),
                containerColor = { Colors.transparent },
                textColor = { Colors.primary },
                action = { input.push(OnboardingAction.Skipped) },
            )
        ),
    )

    private fun demographicsStep(input: OnboardingStepInput): DemographicsStep {
        fun continueButton(isComplete: Boolean) = AsyncTextButton(
            title = StringResource(MHCStrings.demographics_continue),
            enabled = isComplete,
            coroutineScope = { input.scope },
            action = { input.advance(input.step) },
        )

        return DemographicsStep(
            continueButton = input.isDemographicsComplete
                .map { continueButton(isComplete = it) }
                .stateIn(
                    scope = input.scope,
                    started = SharingStarted.WhileSubscribed(),
                    initialValue = continueButton(isComplete = input.isDemographicsComplete.value),
                ),
        )
    }

    override fun countrySelectionSheet(input: OnboardingStepInput): CountrySelectionSheet {
        val selectedCode = input.answers.value.country?.code
        val rows = input.countries.map { country ->
            val flagEmoji = flagEmoji(country.code)
            CountrySelectionSheet.CountryRow(
                label = if (flagEmoji != null) "$flagEmoji  ${country.name}" else country.name,
                selected = country.code == selectedCode,
                onSelect = { input.push(OnboardingAction.CountriesSheetDismissed(country)) },
                matches = { query ->
                    country.name.contains(query, ignoreCase = true) || country.code.contains(query, ignoreCase = true)
                },
            )
        }
        return CountrySelectionSheet(
            rows = rows,
            onClose = { input.push(OnboardingAction.CountriesSheetDismissed(selectedCountry = null)) },
        )
    }

    /**
     * Returns the flag emoji for an ISO 3166-1 alpha-2 country [code], or an empty string when
     * [code] is not two ASCII letters.
     */
    private fun flagEmoji(code: String): String? {
        if (code.length != ISO_ALPHA2_LENGTH || code.any { !it.isLetter() }) return null
        return code.uppercase()
            .map { letter -> REGIONAL_INDICATOR_OFFSET + letter.code }
            .joinToString(separator = "") { codePoint -> String(Character.toChars(codePoint)) }
    }

    companion object {
        // 0x1F1E6 (regional indicator 'A') minus 'A' (0x41) = 127397.
        private const val REGIONAL_INDICATOR_OFFSET = 127397
        private const val ISO_ALPHA2_LENGTH = 2
    }
}
