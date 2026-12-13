//
// This source file is part of the My Heart Counts Android open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package edu.stanford.myheartcounts.dashboard.pastdata

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import edu.stanford.myheartcounts.MHCStrings
import edu.stanford.myheartcounts.dashboard.pastdata.ui.PastTimedWalkTestResultsScreenContent
import edu.stanford.myheartcounts.featureflag.FeatureFlag
import edu.stanford.myheartcounts.featureflag.FeatureFlags
import edu.stanford.myheartcounts.navigation.MHCRoute
import edu.stanford.myheartcounts.navigation.NavigationEvent
import edu.stanford.myheartcounts.navigation.Navigator
import edu.stanford.myheartcounts.task.EventPerformer
import edu.stanford.myheartcounts.timedtest.TimedTestResult
import edu.stanford.myheartcounts.timedtest.TimedTestResultSource
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import org.grovealliance.core.logging.groveLogger
import org.grovealliance.ui.ActionSource
import org.grovealliance.ui.AsyncTextButton
import org.grovealliance.ui.GroveErrorLayout
import org.grovealliance.ui.StringResource
import org.grovealliance.ui.mutableScaffoldState
import java.util.UUID

/**
 * Backs the past timed test results screen: follows the participant's results, opens one at a time
 * on a page of its own, and starts a new test while the timed tests are available. A result that
 * disappears while it is open is closed.
 */
class PastTimedWalkTestResultsViewModel(
    private val source: TimedTestResultSource,
    private val eventPerformer: EventPerformer,
    private val navigator: Navigator,
    featureFlags: FeatureFlags,
    mapper: PastTimedWalkTestResultsMapper,
) : ViewModel() {

    private val logger by groveLogger()
    private val actionSink = ActionSource(::onAction).sink<PastTimedWalkTestResultsAction>()
    private val results = MutableStateFlow<List<TimedTestResult>>(emptyList())
    private val openId = MutableStateFlow<UUID?>(null)
    private val open = combine(results, openId) { results, id -> results.firstOrNull { it.id == id } }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = null,
        )
    private val scaffoldState = mutableScaffoldState(
        appBar = mapper.mapAppBar(
            open = null,
            actionSink = actionSink,
        ),
    )
    private val state = MutableStateFlow<PastTimedWalkTestResultsScreenState>(PastTimedWalkTestResultsScreenState.Loading)
    private val layout = mapper.map(
        input = PastTimedWalkTestResultsInput(
            results = results.asStateFlow(),
            open = open,
            canTakeTests = featureFlags.isEnabled(flag = FeatureFlag.TimedWalkTest),
            scope = viewModelScope,
            actionSink = actionSink,
        ),
    )
    private var observation: Job? = null

    /**
     * The screen's content.
     */
    val screen = PastTimedWalkTestResultsScreenContent(
        scaffoldState = scaffoldState.asScaffoldState(),
        state = state.asStateFlow(),
    )

    init {
        viewModelScope.launch {
            open.collect {
                scaffoldState.setAppBar(
                    appBar = mapper.mapAppBar(
                        open = it,
                        actionSink = actionSink,
                    ),
                )
            }
        }
        load()
    }

    private fun onAction(action: PastTimedWalkTestResultsAction) {
        when (action) {
            PastTimedWalkTestResultsAction.Close -> navigator.push(
                event = NavigationEvent.Close(route = MHCRoute.PastTimedWalkTestResults),
            )
            PastTimedWalkTestResultsAction.Back -> openId.value = null
            PastTimedWalkTestResultsAction.Retry -> load()
            is PastTimedWalkTestResultsAction.TestSelected -> eventPerformer.perform(task = action.task)
            is PastTimedWalkTestResultsAction.ResultSelected -> openId.value = action.id
        }
    }

    private fun load() {
        observation?.cancel()
        state.value = PastTimedWalkTestResultsScreenState.Loading
        observation = viewModelScope.launch {
            source.results().collect { result ->
                result
                    .onSuccess { received ->
                        if (received.none { it.id == openId.value }) openId.value = null
                        results.value = received
                        state.value = PastTimedWalkTestResultsScreenState.Content(layout = layout)
                    }
                    .onFailure {
                        logger.e(it) { "Failed to read the timed test results." }
                        // The error replaces the open result, so the app bar has to leave it too.
                        openId.value = null
                        state.value = PastTimedWalkTestResultsScreenState.Error(layout = errorLayout())
                    }
            }
        }
    }

    private fun errorLayout() = GroveErrorLayout(
        title = StringResource(MHCStrings.timed_test_past_error_title),
        message = StringResource(MHCStrings.timed_test_past_error_message),
        primaryButton = AsyncTextButton(
            title = StringResource(MHCStrings.timed_test_past_retry),
            action = { actionSink.push(PastTimedWalkTestResultsAction.Retry) },
        ),
    )
}
