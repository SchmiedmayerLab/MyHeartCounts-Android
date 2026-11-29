//
// This source file is part of the My Heart Counts Android open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package edu.stanford.myheartcounts.dashboard.score

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import edu.stanford.myheartcounts.MHCStrings
import edu.stanford.myheartcounts.dashboard.HeartHealthScoreSource
import edu.stanford.myheartcounts.dashboard.HeartScoreComponent
import edu.stanford.myheartcounts.dashboard.entry.HeartScoreDataEntry
import edu.stanford.myheartcounts.navigation.MHCRoute
import edu.stanford.myheartcounts.navigation.NavigationEvent
import edu.stanford.myheartcounts.navigation.Navigator
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import org.grovealliance.core.coroutines.runCatchingAsync
import org.grovealliance.core.logging.groveLogger
import org.grovealliance.ui.ActionSource
import org.grovealliance.ui.AsyncTextButton
import org.grovealliance.ui.GroveErrorLayout
import org.grovealliance.ui.StringResource
import org.grovealliance.ui.groveAppBar
import org.grovealliance.ui.mutableScaffoldState
import org.grovealliance.ui.showErrorToast

/**
 * Backs the explanation of the overall heart health score, keeping it current as the scores change,
 * and opens a factor's details or the way to add data for it.
 */
class HeartHealthScoreViewModel(
    private val navigator: Navigator,
    private val scoreSource: HeartHealthScoreSource,
    private val dataEntry: HeartScoreDataEntry,
    private val mapper: HeartHealthScoreMapper,
) : ViewModel() {

    private val logger by groveLogger()
    private val actionSink = ActionSource(::onAction).sink<HeartHealthScoreAction>()
    private val scaffoldState = mutableScaffoldState(
        appBar = groveAppBar {
            title(MHCStrings.heart_score_sheet_title)
            close { actionSink.push(HeartHealthScoreAction.Close) }
        },
    )
    private val layoutState = MutableStateFlow<HeartHealthScoreLayoutState>(HeartHealthScoreLayoutState.Loading)

    /**
     * The screen's content.
     */
    val screen = HeartHealthScoreScreenContent(
        scaffoldState = scaffoldState.asScaffoldState(),
        state = layoutState.asStateFlow(),
    )

    init {
        load()
    }

    private fun load() {
        layoutState.value = HeartHealthScoreLayoutState.Loading
        viewModelScope.launch {
            runCatchingAsync {
                scoreSource.scores.collect { scores ->
                    val layout = mapper.map(
                        input = HeartHealthScoreInput(
                            scores = scores,
                            actionSink = actionSink,
                        ),
                    )
                    layoutState.value = HeartHealthScoreLayoutState.Content(layout = layout)
                }
            }.onFailure { throwable ->
                logger.e(throwable) { "Failed to load the explanation of the heart health score" }
                layoutState.value = HeartHealthScoreLayoutState.Error(layout = errorLayout())
            }
        }
    }

    private fun onAction(action: HeartHealthScoreAction) {
        when (action) {
            is HeartHealthScoreAction.ComponentSelected -> navigator.push(
                event = NavigationEvent.NavigateTo(route = MHCRoute.HeartScoreDetail(component = action.component)),
            )
            is HeartHealthScoreAction.AddDataSelected -> addData(component = action.component)
            HeartHealthScoreAction.Close -> navigator.push(event = NavigationEvent.Close(route = MHCRoute.HeartHealthScore))
        }
    }

    private fun addData(component: HeartScoreComponent) {
        viewModelScope.launch {
            dataEntry.addData(component = component).onFailure { throwable ->
                logger.e(throwable) { "Failed to open the data entry for $component" }
                scaffoldState.showErrorToast(message = StringResource(MHCStrings.heart_score_add_data_error))
            }
        }
    }

    private fun errorLayout() = GroveErrorLayout(
        title = StringResource(MHCStrings.heart_health_error_title),
        message = StringResource(MHCStrings.heart_health_error_message),
        primaryButton = AsyncTextButton(
            title = StringResource(MHCStrings.heart_health_error_retry),
            action = { load() },
        ),
    )
}
