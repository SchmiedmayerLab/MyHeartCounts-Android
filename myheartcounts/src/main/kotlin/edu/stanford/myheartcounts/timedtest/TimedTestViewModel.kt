//
// This source file is part of the My Heart Counts Android open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package edu.stanford.myheartcounts.timedtest

import android.Manifest
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import edu.stanford.myheartcounts.navigation.MHCRoute
import edu.stanford.myheartcounts.navigation.NavigationEvent
import edu.stanford.myheartcounts.navigation.Navigator
import edu.stanford.myheartcounts.timedtest.ui.TimedTestScreenContent
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import org.grovealliance.foundation.JsonSerializer
import org.grovealliance.ui.ActionSource
import org.grovealliance.ui.EventSink
import org.grovealliance.ui.PermissionResult
import org.grovealliance.ui.mutableScaffoldState

/**
 * Backs the timed test screen: explains the test, follows it while it runs and shows its result. The
 * test itself belongs to the [controller], so it goes on when the screen is gone.
 */
class TimedTestViewModel(
    savedStateHandle: SavedStateHandle,
    private val controller: TimedTestController,
    private val navigator: Navigator,
    private val mapper: TimedTestMapper,
) : ViewModel() {
    private val encodedRequest = requireNotNull(savedStateHandle.get<String>(KEY_REQUEST))
    private val request = JsonSerializer.decode(
        text = encodedRequest,
        deserializer = TimedTestRequest.serializer(),
    )

    init {
        // How another test ended belongs to that test's screen, which is gone. Dismissed before the
        // screen is built, so it never shows it.
        val ended = when (val state = controller.currentState) {
            is TimedTestState.Finished -> state.result.test
            is TimedTestState.Interrupted -> state.test.test
            else -> null
        }
        if (ended != null && ended != request.test) controller.dismiss()
    }

    private val actionSink = ActionSource(::onAction).sink<TimedTestAction>()
    private val eventSink = EventSink<TimedTestEvent>()
    private val problem = MutableStateFlow<TimedTestProblem?>(null)
    private var hasAskedForDistancePermissions = false
    private val scaffoldState = mutableScaffoldState(
        appBar = mapper.mapAppBar(
            state = controller.currentState,
            actionSink = actionSink,
        ),
    )

    val screen = TimedTestScreenContent(
        scaffoldState = scaffoldState.asScaffoldState(),
        sections = combine(controller.state, problem) { state, problem ->
            sections(
                state = state,
                problem = problem,
            )
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(),
            initialValue = sections(
                state = controller.currentState,
                problem = null,
            ),
        ),
        isTestInProgress = controller.state.map { it.isInProgress }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(),
            initialValue = controller.currentState.isInProgress,
        ),
        events = eventSink.source(),
        actionSink = actionSink,
    )

    private val TimedTestState.isInProgress get() = this is TimedTestState.Running || this is TimedTestState.Finishing

    init {
        viewModelScope.launch {
            controller.state.collect {
                scaffoldState.setAppBar(
                    appBar = mapper.mapAppBar(
                        state = it,
                        actionSink = actionSink,
                    ),
                )
            }
        }
    }

    public override fun onCleared() {
        controller.dismiss()
    }

    private fun sections(state: TimedTestState, problem: TimedTestProblem?) = mapper.map(
        input = TimedTestInput(
            test = request.test,
            state = state,
            problem = problem,
            scope = viewModelScope,
            actionSink = actionSink,
        ),
    )

    private fun onAction(action: TimedTestAction) {
        when (action) {
            TimedTestAction.Close -> navigator.push(event = NavigationEvent.Close(route = MHCRoute.TimedTest(request = encodedRequest)))
            TimedTestAction.StartSelected -> start()
            TimedTestAction.CancelSelected -> viewModelScope.launch {
                controller.discard()
                onAction(action = TimedTestAction.Close)
            }
            is TimedTestAction.PermissionChanged -> when (action.result) {
                is PermissionResult.Granted -> start()
                is PermissionResult.Denied -> problem.value = TimedTestProblem.MissingPermission
            }
            TimedTestAction.DistancePermissionsAnswered -> {
                // The answer can reach a screen recreated after the app was closed, which hasn't asked yet.
                hasAskedForDistancePermissions = true
                start()
            }
            TimedTestAction.SettingsSelected -> navigator.push(event = NavigationEvent.OpenAppDetailsSettings)
            TimedTestAction.DemographicsSelected -> navigator.push(event = NavigationEvent.NavigateTo(route = MHCRoute.Demographics))
            is TimedTestAction.ReferenceSelected -> navigator.push(event = NavigationEvent.OpenUrl(url = action.url))
        }
    }

    /**
     * Starts the test, first asking once for the permissions that let it measure its distance more
     * precisely. Without them, the test starts all the same.
     */
    private fun start() {
        val distancePermissions = controller.missingDistancePermissions
        if (distancePermissions.isNotEmpty() && !hasAskedForDistancePermissions) {
            hasAskedForDistancePermissions = true
            eventSink.push(TimedTestEvent.RequestDistancePermissions(permissions = distancePermissions))
            return
        }
        val completion = when (val current = controller.currentState) {
            // Once a test finished, its task is completed, and repeating the test completes nothing more.
            is TimedTestState.Finished -> TimedTestCompletion.None
            // An interrupted attempt completed nothing, so trying again completes what it would have.
            is TimedTestState.Interrupted -> current.test.completion
            else -> request.completion
        }
        controller.start(
            test = request.test,
            completion = completion,
        )
            .onSuccess { problem.value = null }
            .onFailure { failure ->
                when (failure) {
                    is TimedTestStartException.MissingPermission ->
                        eventSink.push(TimedTestEvent.RequestPermission(permission = Manifest.permission.ACTIVITY_RECOGNITION))
                    is TimedTestStartException.MissingHeight -> problem.value = TimedTestProblem.MissingHeight
                    is TimedTestStartException.NoStepCounter -> problem.value = TimedTestProblem.NoStepCounter
                    else -> Unit
                }
            }
    }

    companion object {
        /**
         * The key of the encoded [TimedTestRequest] among the screen's arguments.
         */
        const val KEY_REQUEST = "request"
    }
}
