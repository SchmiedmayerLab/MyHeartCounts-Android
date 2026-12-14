//
// This source file is part of the My Heart Counts Android open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package edu.stanford.myheartcounts

import android.content.Intent
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import edu.stanford.myheartcounts.account.overview.MHCAccountOverviewScreen
import edu.stanford.myheartcounts.account.verifyemail.ui.VerifyEmailScreen
import edu.stanford.myheartcounts.comorbidities.ui.ComorbiditiesScreen
import edu.stanford.myheartcounts.consentforms.ui.SignedConsentFormsScreen
import edu.stanford.myheartcounts.dashboard.detail.HeartScoreDetailScreen
import edu.stanford.myheartcounts.dashboard.entry.HeartScoreEntryScreen
import edu.stanford.myheartcounts.dashboard.pastdata.PastTimedWalkTestResultsScreen
import edu.stanford.myheartcounts.dashboard.score.HeartHealthScoreScreen
import edu.stanford.myheartcounts.debug.DebugHost
import edu.stanford.myheartcounts.demographics.ui.DemographicsScreen
import edu.stanford.myheartcounts.demographics.ui.DemographicsScreenMode
import edu.stanford.myheartcounts.healthproviders.HealthProviderAuthorization
import edu.stanford.myheartcounts.healthproviders.ui.HealthProvidersScreen
import edu.stanford.myheartcounts.missed.MissedTasksScreen
import edu.stanford.myheartcounts.navigation.ExternalAppIntentMapper
import edu.stanford.myheartcounts.navigation.MHCRoute
import edu.stanford.myheartcounts.navigation.NavigationEvent
import edu.stanford.myheartcounts.navigation.Navigator
import edu.stanford.myheartcounts.notification.MHCNotificationTracking
import edu.stanford.myheartcounts.notification.MHCNudgeNotifications.Companion.FCM_MESSAGE_ID_EXTRA
import edu.stanford.myheartcounts.onboarding.OnboardingScreen
import edu.stanford.myheartcounts.privacy.ui.PrivacyPolicyScreen
import edu.stanford.myheartcounts.promptedactions.ui.PromptedActionsScreen
import edu.stanford.myheartcounts.stats.ParticipationStatsScreen
import edu.stanford.myheartcounts.study.StudyScreen
import edu.stanford.myheartcounts.ui.MHCAppTheme
import edu.stanford.myheartcounts.withdrawal.ui.WithdrawalFormScreen
import edu.stanford.myheartcounts.workoutpreference.ui.WorkoutPreferenceScreen
import edu.stanford.myheartcounts.workoutpreference.ui.WorkoutPreferenceScreenMode
import kotlinx.coroutines.launch
import org.grovealliance.core.coroutines.Concurrency
import org.grovealliance.core.dependency
import org.grovealliance.core.viewmodel.groveViewModel
import org.grovealliance.license.LicenseInformationScreen
import org.grovealliance.questionnaire.QuestionnaireScreen
import org.grovealliance.scheduler.SchedulerNotifications
import org.grovealliance.ui.ConsumeEvents
import org.grovealliance.ui.bottomSheetSceneStrategy
import org.grovealliance.ui.crossFade
import org.grovealliance.ui.horizontalSlideBackward
import org.grovealliance.ui.horizontalSlideForward
import org.grovealliance.ui.modal
import org.grovealliance.ui.sheet
import org.grovealliance.ui.verticalModalEnter

/**
 * The single activity hosting the app. It renders the active top-level route in a [NavDisplay] and
 * applies navigation requests collected from the [Navigator] to the back stack.
 */
class MainActivity : AppCompatActivity() {

    private val navigator by dependency<Navigator>()
    private val sceneStrategies = listOf(bottomSheetSceneStrategy<NavKey>())
    private val notificationTracking by dependency<MHCNotificationTracking>()
    private val schedulerNotifications by dependency<SchedulerNotifications>()
    private val concurrency by dependency<Concurrency>()
    private val externalAppIntents by dependency<ExternalAppIntentMapper>()
    private val healthProviderAuthorization by dependency<HealthProviderAuthorization>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // A recreated activity is handed its launch intent again, and that open was already recorded.
        if (savedInstanceState == null) {
            trackNotificationOpen(intent = intent)
            handleRedirect(intent = intent)
        }

        setContent {
            MHCAppTheme {
                AppContent()
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        // The activity is `singleInstance`, so a notification tapped while the app is already
        // running arrives here rather than through `onCreate`.
        setIntent(intent)
        trackNotificationOpen(intent = intent)
        handleRedirect(intent = intent)
    }

    override fun onStart() {
        super.onStart()
        healthProviderAuthorization.onAppForegrounded()
    }

    override fun onStop() {
        super.onStop()
        healthProviderAuthorization.onAppBackgrounded()
    }

    /**
     * Hands the backend's redirect at the end of a provider's authorization over, when this launch
     * came from one.
     */
    private fun handleRedirect(intent: Intent) {
        val url = intent.takeIf { it.action == Intent.ACTION_VIEW }?.dataString ?: return
        if (healthProviderAuthorization.handleRedirect(url = url)) intent.data = null
    }

    /**
     * Records that the participant opened a remote nudge or a task reminder, when this launch came
     * from one.
     */
    private fun trackNotificationOpen(intent: Intent?) {
        if (intent == null) return
        trackNudgeOpen(intent = intent)
        trackReminderOpen(intent = intent)
    }

    /**
     * Records that the participant opened the task reminder this launch came from, if any.
     */
    private fun trackReminderOpen(intent: Intent) {
        val reminder = schedulerNotifications.openedNotification(intent = intent) ?: return
        // Consumed, so that nothing handed this intent again can count the same open twice. A
        // reminder's launch intent carries nothing but the reminder.
        intent.replaceExtras(Bundle())

        concurrency.ioCoroutineScope().launch {
            notificationTracking.trackDidOpen(reminder = reminder)
        }
    }

    /**
     * Records that the participant opened a remote nudge, when this launch came from one.
     *
     * Firebase Cloud Messaging puts its own extras on the launch intent of a notification it
     * displayed, so their presence is what distinguishes a tap on a nudge from an ordinary launch.
     */
    private fun trackNudgeOpen(intent: Intent) {
        val notificationId = intent.extras?.getString(FCM_MESSAGE_ID_EXTRA) ?: return
        val payload = intent.extras
            ?.keySet()
            .orEmpty()
            .filterNot { it.startsWith(FCM_INTERNAL_EXTRA_PREFIX) }
            .mapNotNull { key -> intent.extras?.getString(key)?.let { key to it } }
            .toMap()
        // Consumed, so that nothing handed this intent again can count the same open twice.
        intent.removeExtra(FCM_MESSAGE_ID_EXTRA)

        concurrency.ioCoroutineScope().launch {
            notificationTracking.trackDidOpen(notificationId = notificationId, payload = payload)
        }
    }

    /**
     * Starts the app's launch activity in a new task and ends this process, so the app starts over.
     */
    private fun restartApp() {
        val launch = packageManager.getLaunchIntentForPackage(packageName) ?: return
        startActivity(launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK))
        finishAffinity()
        Runtime.getRuntime().exit(0)
    }

    @Composable
    private fun AppContent() {
        val viewModel = groveViewModel<MainActivityViewModel>()
        val state by viewModel.state.collectAsStateWithLifecycle()
        val initialRoot = when (val current = state) {
            is MainActivityState.Error -> {
                current.layout.Content(modifier = Modifier.safeDrawingPadding())
                return
            }
            is MainActivityState.Content -> current.initialRoot
        }
        val backStack = rememberNavBackStack(initialRoot)
        NavigationEvents(backStack = backStack)

        NavDisplay(
            backStack = backStack,
            sceneStrategies = sceneStrategies,
            transitionSpec = { horizontalSlideForward },
            popTransitionSpec = { horizontalSlideBackward },
            predictivePopTransitionSpec = { horizontalSlideBackward },
            entryDecorators = listOf(
                rememberSaveableStateHolderNavEntryDecorator(),
                rememberViewModelStoreNavEntryDecorator(),
            ),
            entryProvider = entryProvider {
                entry<MHCRoute.Root.Onboarding>(
                    metadata = NavDisplay.transitionSpec { crossFade },
                ) {
                    OnboardingScreen()
                }
                entry<MHCRoute.Root.Study>(
                    metadata = NavDisplay.transitionSpec { verticalModalEnter },
                ) {
                    StudyScreen()
                }
                entry<MHCRoute.AccountOverview> {
                    MHCAccountOverviewScreen()
                }
                sheet<MHCRoute.PromptedActions> { route ->
                    PromptedActionsScreen(mode = route.mode)
                }
                sheet<MHCRoute.VerifyEmail> {
                    VerifyEmailScreen()
                }
                sheet<MHCRoute.PrivacyPolicy> {
                    PrivacyPolicyScreen()
                }
                entry<MHCRoute.WithdrawalForm> {
                    WithdrawalFormScreen()
                }
                entry<MHCRoute.SignedConsentForms> {
                    SignedConsentFormsScreen()
                }
                entry<MHCRoute.LicenseInformation> {
                    LicenseInformationScreen(
                        onDismiss = { navigator.push(event = NavigationEvent.Close(route = MHCRoute.LicenseInformation)) },
                    )
                }
                entry<MHCRoute.Demographics> {
                    DemographicsScreen(mode = DemographicsScreenMode.Complete)
                }
                entry<MHCRoute.Comorbidities> {
                    ComorbiditiesScreen()
                }
                entry<MHCRoute.HealthProviders> {
                    HealthProvidersScreen()
                }
                entry<MHCRoute.WorkoutPreference> {
                    WorkoutPreferenceScreen(
                        mode = WorkoutPreferenceScreenMode.Standalone,
                        onDismiss = { navigator.push(event = NavigationEvent.Close(route = MHCRoute.WorkoutPreference)) },
                        onSaved = { navigator.push(event = NavigationEvent.Close(route = MHCRoute.WorkoutPreference)) },
                    )
                }
                modal<MHCRoute.Questionnaire> { route ->
                    QuestionnaireScreen(
                        questionnaireId = route.questionnaireId,
                        onDismiss = { navigator.push(event = NavigationEvent.Close(route = route)) },
                    )
                }
                entry<MHCRoute.MissedTasks> {
                    MissedTasksScreen()
                }
                sheet<MHCRoute.HeartScoreDetail> { route ->
                    HeartScoreDetailScreen(component = route.component)
                }
                modal<MHCRoute.HeartHealthScore> {
                    HeartHealthScoreScreen()
                }
                sheet<MHCRoute.HeartScoreEntry> { route ->
                    HeartScoreEntryScreen(component = route.component)
                }
                entry<MHCRoute.PastTimedWalkTestResults> {
                    PastTimedWalkTestResultsScreen()
                }
                sheet<MHCRoute.ParticipationStats> {
                    ParticipationStatsScreen()
                }
            }
        )

        DebugHost()
    }

    @Composable
    private fun NavigationEvents(backStack: NavBackStack<NavKey>) {
        ConsumeEvents(navigator.events) { event ->
            when (event) {
                is NavigationEvent.Pop -> backStack.removeLastOrNull()
                is NavigationEvent.SwitchRoot -> {
                    backStack.clear()
                    backStack.add(event.root)
                }

                is NavigationEvent.ExternalApp -> startActivity(externalAppIntents.mapIntent(app = event))
                NavigationEvent.RestartApp -> restartApp()

                is NavigationEvent.NavigateTo -> if (event.route !in backStack) backStack.add(event.route)
                is NavigationEvent.Close -> backStack.remove(event.route)
            }
        }
    }
}

/**
 * Firebase's own bookkeeping extras, which say nothing about the nudge itself.
 */
private const val FCM_INTERNAL_EXTRA_PREFIX = "google."
