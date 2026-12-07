//
// This source file is part of the My Heart Counts Android open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package edu.stanford.myheartcounts.timedtest

import android.Manifest
import androidx.lifecycle.SavedStateHandle
import com.google.common.truth.Truth.assertThat
import edu.stanford.myheartcounts.navigation.FakeNavigator
import edu.stanford.myheartcounts.navigation.MHCRoute
import edu.stanford.myheartcounts.navigation.NavigationEvent
import edu.stanford.myheartcounts.standard.FakeMeasurementUnitsProvider
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.grovealliance.core.foundation.FakeTimeProvider
import org.grovealliance.testing.concurrency.MainDispatcherRule
import org.grovealliance.ui.PermissionResult
import org.grovealliance.ui.consumeAll
import org.junit.Rule
import org.junit.Test
import java.time.Instant

class TimedTestViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()
    private val request = TimedTestRequestFixtures.create()

    private val controller = FakeTimedTestController()
    private val navigator = FakeNavigator()
    private val timeProvider = FakeTimeProvider()

    @Test
    fun `starts the requested test`() {
        // when
        viewModel().push(action = TimedTestAction.StartSelected)

        // then
        assertThat(controller.starts).containsExactly(request)
    }

    @Test
    fun `repeating a finished test completes nothing more`() {
        // given
        controller.setState(state = TimedTestState.Finished(result = TimedTestResultFixtures.create()))

        // when
        viewModel().push(action = TimedTestAction.StartSelected)

        // then
        assertThat(controller.starts).containsExactly(request.copy(completion = TimedTestCompletion.None))
    }

    @Test
    fun `trying an interrupted test again completes what it would have`() {
        // given
        val task = TimedTestCompletion.ScheduledTask(
            taskId = "walk",
            occurrenceStart = Instant.parse("2026-01-01T00:00:00Z"),
        )
        controller.setState(
            state = TimedTestState.Interrupted(
                test = ActiveTimedTestFixtures.create(
                    test = request.test,
                    completion = task,
                ),
                isRecovered = false,
            ),
        )

        // when
        viewModel().push(action = TimedTestAction.StartSelected)

        // then
        assertThat(controller.starts).containsExactly(request.copy(completion = task))
    }

    @Test
    fun `forgets how another test ended`() {
        // given
        controller.setState(
            state = TimedTestState.Finished(
                result = TimedTestResultFixtures.create(test = TimedTestResultFixtures.twelveMinuteRun),
            ),
        )

        // when
        viewModel().push(action = TimedTestAction.StartSelected)

        // then
        assertThat(controller.dismisses).isEqualTo(1)
        assertThat(controller.starts).containsExactly(request)
    }

    @Test
    fun `keeps how the same test ended`() {
        // given
        controller.setState(state = TimedTestState.Finished(result = TimedTestResultFixtures.create()))

        // when
        viewModel()

        // then
        assertThat(controller.dismisses).isEqualTo(0)
    }

    @Test
    fun `says what keeps the test from starting`() = runTest {
        // given
        val failures = listOf(
            TimedTestStartException.MissingHeight(),
            TimedTestStartException.NoStepCounter(),
        )

        // when
        val shown = failures.map { failure ->
            controller.setStartResult(result = Result.failure(failure))
            val viewModel = viewModel()
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.screen.sections.collect() }
            viewModel.push(action = TimedTestAction.StartSelected)
            viewModel.screen.sections.value.sections.any { it.key == "problem" }
        }
        val denied = viewModel().also { viewModel ->
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.screen.sections.collect() }
            viewModel.push(
                action = TimedTestAction.PermissionChanged(
                    result = PermissionResult.Denied(
                        permission = Manifest.permission.ACTIVITY_RECOGNITION,
                        shouldShowRationale = false,
                    ),
                ),
            )
        }

        // then
        assertThat(shown).containsExactly(true, true)
        assertThat(denied.screen.sections.value.sections.map { it.key }).contains("problem")
    }

    @Test
    fun `asks for the missing permission and starts once it is granted`() {
        // given
        controller.setStartResult(result = Result.failure(TimedTestStartException.MissingPermission()))
        val viewModel = viewModel()
        viewModel.push(action = TimedTestAction.StartSelected)
        val events = viewModel.screen.events.consumeAll()
        controller.setStartResult(result = Result.success(Unit))

        // when
        viewModel.push(
            action = TimedTestAction.PermissionChanged(
                result = PermissionResult.Granted(permission = Manifest.permission.ACTIVITY_RECOGNITION),
            ),
        )

        // then
        assertThat(events).containsExactly(
            TimedTestEvent.RequestPermission(permission = Manifest.permission.ACTIVITY_RECOGNITION),
        )
        assertThat(controller.starts).hasSize(2)
    }

    @Test
    fun `asks once for the location before starting, and starts whatever the answer`() {
        // given
        val permissions = listOf(Manifest.permission.ACCESS_COARSE_LOCATION, Manifest.permission.ACCESS_FINE_LOCATION)
        controller.setMissingDistancePermissions(permissions = permissions)
        val viewModel = viewModel()
        viewModel.push(action = TimedTestAction.StartSelected)
        val startsBeforeAnswer = controller.starts.size

        // when
        viewModel.push(action = TimedTestAction.DistancePermissionsAnswered)

        // then
        assertThat(viewModel.screen.events.consumeAll()).containsExactly(
            TimedTestEvent.RequestDistancePermissions(permissions = permissions),
        )
        assertThat(startsBeforeAnswer).isEqualTo(0)
        assertThat(controller.starts).containsExactly(request)
    }

    @Test
    fun `starts when the location answer reaches a recreated screen`() {
        // given
        controller.setMissingDistancePermissions(
            permissions = listOf(Manifest.permission.ACCESS_COARSE_LOCATION, Manifest.permission.ACCESS_FINE_LOCATION),
        )
        val viewModel = viewModel()

        // when
        viewModel.push(action = TimedTestAction.DistancePermissionsAnswered)

        // then
        assertThat(viewModel.screen.events.consumeAll()).isEmpty()
        assertThat(controller.starts).containsExactly(request)
    }

    @Test
    fun `opens the places where a problem can be fixed`() {
        // given
        val viewModel = viewModel()

        // when
        viewModel.push(action = TimedTestAction.SettingsSelected)
        viewModel.push(action = TimedTestAction.DemographicsSelected)

        // then
        assertThat(navigator.pushedEvents).containsExactly(
            NavigationEvent.OpenAppDetailsSettings,
            NavigationEvent.NavigateTo(route = MHCRoute.Demographics),
        ).inOrder()
    }

    @Test
    fun `cancelling ends the test and closes the screen`() {
        // when
        viewModel().push(action = TimedTestAction.CancelSelected)

        // then
        assertThat(controller.discards).isEqualTo(1)
        assertThat(navigator.pushedEvents).containsExactly(NavigationEvent.Close(route = request.toRoute()))
    }

    private fun TimedTestViewModel.push(action: TimedTestAction) = screen.actionSink.push(action)

    private fun viewModel() = TimedTestViewModel(
        savedStateHandle = SavedStateHandle(mapOf(TimedTestViewModel.KEY_REQUEST to request.toRoute().request)),
        controller = controller,
        navigator = navigator,
        mapper = TimedTestMapperImpl(
            resultMapper = TimedTestResultRowMapperImpl(
                timeProvider = timeProvider,
                unitsProvider = FakeMeasurementUnitsProvider(),
            ),
            timeProvider = timeProvider,
        ),
    )
}
