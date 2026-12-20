//
// This source file is part of the My Heart Counts Android open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package edu.stanford.myheartcounts.study

import androidx.activity.compose.BackHandler
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import edu.stanford.myheartcounts.MHCDrawables
import edu.stanford.myheartcounts.MHCStrings
import edu.stanford.myheartcounts.dashboard.HeartHealthScreen
import edu.stanford.myheartcounts.home.HomeScreen
import edu.stanford.myheartcounts.upcoming.UpcomingTasksScreen
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import org.grovealliance.ui.ActionSink
import org.grovealliance.ui.ActionSource
import org.grovealliance.ui.ComposableContent
import org.grovealliance.ui.GroveNavBar
import org.grovealliance.ui.GroveScaffold
import org.grovealliance.ui.GroveScaffoldState
import org.grovealliance.ui.ImageResource
import org.grovealliance.ui.StringResource
import org.grovealliance.ui.groveFloatingNavBar
import org.grovealliance.ui.horizontalSlideBackward
import org.grovealliance.ui.horizontalSlideForward

/**
 * Holds the selected [StudyTab] for the study content and builds its [StudyScreenContent].
 *
 * The selection lives in [tabSelection], so the app reopens on the tab the participant last chose.
 */
class StudyViewModel(
    private val tabSelection: StudyTabSelection,
) : ViewModel() {
    private val actionSource = ActionSource(::onAction)

    val screen = StudyScreenContent(
        scaffoldState = GroveScaffoldState(navBar = navBar()),
        selectedTab = tabSelection.selectedTab,
        actionSink = actionSource.sink(),
    )

    private fun navBar(): GroveNavBar {
        val selectedTab = tabSelection.selectedTab
        val selectedIndex = selectedTab
            .map { it.ordinal }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.Eagerly,
                initialValue = selectedTab.value.ordinal,
            )
        return groveFloatingNavBar(selectedIndex = selectedIndex) {
            StudyTab.entries.forEach { tab ->
                item(
                    title = StringResource(tab.label),
                    image = ImageResource(tab.icon),
                ) { onAction(StudyAction.TabClicked(tab = tab)) }
            }
        }
    }

    private fun onAction(action: StudyAction) {
        when (action) {
            is StudyAction.TabClicked -> selectTab(action.tab)
            StudyAction.BackPressed -> selectTab(StudyTab.Home)
        }
    }

    private fun selectTab(tab: StudyTab) {
        tabSelection.select(tab = tab)
    }
}

/**
 * The bottom-navigation tabs of the study content, each backed by its own screen and identified by
 * a stable [id] that does not change with the constant's name or position.
 */
enum class StudyTab(val id: String, @StringRes val label: Int, @DrawableRes val icon: Int) {
    Home(id = "home", label = MHCStrings.home_tab_home, icon = MHCDrawables.ic_heart),
    Upcoming(id = "upcoming", label = MHCStrings.home_tab_upcoming, icon = MHCDrawables.ic_calendar_check),
    HeartHealth(id = "heartHealth", label = MHCStrings.home_tab_heart_health, icon = MHCDrawables.ic_stethoscope),
}

/**
 * The study content shown after onboarding: renders the [selectedTab] screen behind the nav bar of
 * [scaffoldState] and dispatches back presses through [actionSink]. Back is intercepted while off
 * the first tab to return there.
 */
data class StudyScreenContent(
    val scaffoldState: GroveScaffoldState,
    val selectedTab: StateFlow<StudyTab>,
    val actionSink: ActionSink<StudyAction>,
) : ComposableContent {
    @Composable
    override fun Content(modifier: Modifier) {
        val tab by selectedTab.collectAsStateWithLifecycle()

        BackHandler(enabled = tab != StudyTab.Home) {
            actionSink.push(StudyAction.BackPressed)
        }

        GroveScaffold(state = scaffoldState) {
            AnimatedContent(
                targetState = tab,
                modifier = modifier.fillMaxSize(),
                transitionSpec = {
                    if (targetState.ordinal > initialState.ordinal) horizontalSlideForward else horizontalSlideBackward
                },
                label = "StudyTab",
            ) { shown ->
                when (shown) {
                    StudyTab.Home -> HomeScreen()
                    StudyTab.Upcoming -> UpcomingTasksScreen()
                    StudyTab.HeartHealth -> HeartHealthScreen()
                }
            }
        }
    }
}

/**
 * A user interaction within the study experience for the view model to act on.
 */
sealed interface StudyAction {

    /**
     * The user selected [tab] in the bottom navigation.
     */
    data class TabClicked(val tab: StudyTab) : StudyAction

    /**
     * The user pressed back.
     */
    data object BackPressed : StudyAction
}
