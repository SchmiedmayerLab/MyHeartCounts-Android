//
// This source file is part of the My Heart Counts Android open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package edu.stanford.myheartcounts.navigation

import androidx.navigation3.runtime.NavKey
import edu.stanford.myheartcounts.dashboard.HeartScoreComponent
import edu.stanford.myheartcounts.promptedactions.PromptedActionsMode
import kotlinx.serialization.Serializable
import org.grovealliance.ui.EventSink
import org.grovealliance.ui.EventSourceFlow

/**
 * App-wide navigation dispatcher. Producers call [push]; consumers collect [events] and apply
 * each one to the back stack.
 */
interface Navigator {

    /**
     * The stream of pending navigation requests.
     */
    val events: EventSourceFlow<NavigationEvent>

    /**
     * Enqueues [event] for consumers to apply.
     */
    fun push(event: NavigationEvent)
}

/**
 * Default [Navigator] implementation.
 */
class NavigatorImpl : Navigator {
    private val eventSink = EventSink<NavigationEvent>()

    override val events = eventSink.source()

    override fun push(event: NavigationEvent) {
        eventSink.push(event)
    }
}

/**
 * A navigation request to be applied to the back stack.
 */
sealed interface NavigationEvent {

    /**
     * Removes the top destination from the back stack.
     */
    data object Pop : NavigationEvent

    /**
     * Replaces the entire back stack with [root].
     */
    data class SwitchRoot(val root: MHCRoute.Root) : NavigationEvent

    /**
     * A request that leaves the app for another one, such as the browser or system settings.
     */
    sealed interface ExternalApp : NavigationEvent

    /**
     * Launches system app settings with [action].
     */
    data class LaunchAppSettings(val action: String) : ExternalApp

    /**
     * Opens the app's page in the system settings, where its permissions can be changed.
     */
    data object OpenAppDetailsSettings : ExternalApp

    /**
     * Opens the system setting for choosing the app's language.
     */
    data object OpenAppLanguageSettings : ExternalApp

    /**
     * Opens the participant's email app, if one is installed.
     */
    data object OpenMailApp : ExternalApp

    /**
     * Opens [url] in an external browser.
     */
    data class OpenUrl(val url: String) : ExternalApp

    /**
     * Opens the homepage of the participant's study variant in an external browser.
     */
    data object OpenStudyHomepage : ExternalApp

    /**
     * Offers the file at the content [uri], of [mimeType], to other apps through the system share
     * sheet.
     */
    data class ShareFile(
        val uri: String,
        val mimeType: String,
    ) : ExternalApp

    /**
     * Relaunches the app in a new process, so that state read at startup, such as feature flags,
     * is read again.
     */
    data object RestartApp : NavigationEvent

    /**
     * Navigates to a specific route by pushing it onto the back stack
     */
    data class NavigateTo(val route: MHCRoute) : NavigationEvent

    /**
     * Removes [route] from the back stack if it is there, and does nothing otherwise, so it is safe
     * to request after the root has already been switched.
     */
    data class Close(val route: MHCRoute) : NavigationEvent
}

/**
 * Top-level destinations of the app. The active route is derived from app state rather than from a
 * user-manipulated back stack — these are mutually exclusive phases.
 */
@Serializable
sealed interface MHCRoute : NavKey {

    /**
     * The mutually exclusive root phases of the app. Exactly one is active at a time.
     */
    @Serializable
    sealed interface Root : MHCRoute {

        /**
         * The onboarding flow, shown until onboarding is complete.
         */
        @Serializable
        data object Onboarding : Root

        /**
         * The post-onboarding study experience with its tab navigation.
         */
        @Serializable
        data object Study : Root
    }

    /**
     * The account overview, shown over the active root phase.
     */
    @Serializable
    data object AccountOverview : MHCRoute

    /**
     * The app's third-party software and licenses.
     */
    @Serializable
    data object LicenseInformation : MHCRoute

    /**
     * The consent forms the participant has signed.
     */
    @Serializable
    data object SignedConsentForms : MHCRoute

    /**
     * Verifying the participant's email address.
     */
    @Serializable
    data object VerifyEmail : MHCRoute

    /**
     * The privacy policy of the participant's study variant.
     */
    @Serializable
    data object PrivacyPolicy : MHCRoute

    /**
     * The form in which the participant signs their withdrawal from the study.
     */
    @Serializable
    data object WithdrawalForm : MHCRoute

    /**
     * The actions the participant is prompted to take, those of [mode].
     */
    @Serializable
    data class PromptedActions(val mode: PromptedActionsMode) : MHCRoute

    /**
     * The participant's editable demographic information.
     */
    @Serializable
    data object Demographics : MHCRoute

    /**
     * The participant's comorbidities and when each was diagnosed.
     */
    @Serializable
    data object Comorbidities : MHCRoute

    /**
     * The participant's preferred workout types and notification time.
     */
    @Serializable
    data object WorkoutPreference : MHCRoute

    /**
     * The questionnaire named [questionnaireId], shown over the active root phase.
     */
    @Serializable
    data class Questionnaire(val questionnaireId: String) : MHCRoute

    /**
     * A timed walking or running test, shown over the active root phase. [request] is the encoded
     * [TimedTestRequest][edu.stanford.myheartcounts.timedtest.TimedTestRequest].
     */
    @Serializable
    data class TimedTest(val request: String) : MHCRoute

    /**
     * The tasks the participant missed recently, shown over the study phase.
     */
    @Serializable
    data object MissedTasks : MHCRoute

    /**
     * The details of one [component] of the participant's heart health score, shown over the study
     * phase.
     */
    @Serializable
    data class HeartScoreDetail(val component: HeartScoreComponent) : MHCRoute

    /**
     * How the participant's overall heart health score is calculated, with ways to complete it.
     */
    @Serializable
    data object HeartHealthScore : MHCRoute

    /**
     * A new measurement for a score component.
     */
    @Serializable
    data class HeartScoreEntry(val component: HeartScoreComponent) : MHCRoute

    /**
     * The participant's study participation statistics, shown over the study phase.
     */
    @Serializable
    data object ParticipationStats : MHCRoute

    /**
     * The participant's past timed walking and running test results.
     */
    @Serializable
    data object PastTimedWalkTestResults : MHCRoute
}
