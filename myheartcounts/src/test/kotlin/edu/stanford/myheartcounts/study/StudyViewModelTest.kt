//
// This source file is part of the My Heart Counts Android open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package edu.stanford.myheartcounts.study

import com.google.common.truth.Truth.assertThat
import edu.stanford.myheartcounts.navigation.FakeNavigator
import edu.stanford.myheartcounts.navigation.NavigationEvent
import edu.stanford.myheartcounts.timedtest.ActiveTimedTestFixtures
import edu.stanford.myheartcounts.timedtest.FakeTimedTestController
import edu.stanford.myheartcounts.timedtest.TimedTestCompletion
import edu.stanford.myheartcounts.timedtest.TimedTestRequestFixtures
import edu.stanford.myheartcounts.timedtest.TimedTestResultFixtures
import edu.stanford.myheartcounts.timedtest.TimedTestState
import org.grovealliance.storage.local.InMemoryKeyValueStorage
import org.grovealliance.testing.concurrency.MainDispatcherRule
import org.junit.Rule
import org.junit.Test

class StudyViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()
    private val tabSelection = StudyTabSelectionImpl(storage = InMemoryKeyValueStorage())
    private val timedTests = FakeTimedTestController()
    private val navigator = FakeNavigator()
    private val activeTest = ActiveTimedTestFixtures.create()

    @Test
    fun `selects the clicked tab`() {
        // given
        val viewModel = viewModel()

        // when
        viewModel.screen.actionSink.push(StudyAction.TabClicked(tab = StudyTab.Upcoming))

        // then
        assertThat(viewModel.screen.selectedTab.value).isEqualTo(StudyTab.Upcoming)
        assertThat(tabSelection.selectedTab.value).isEqualTo(StudyTab.Upcoming)
    }

    @Test
    fun `returns to the home tab on back`() {
        // given
        val viewModel = viewModel()
        viewModel.screen.actionSink.push(StudyAction.TabClicked(tab = StudyTab.HeartHealth))

        // when
        viewModel.screen.actionSink.push(StudyAction.BackPressed)

        // then
        assertThat(tabSelection.selectedTab.value).isEqualTo(StudyTab.Home)
    }

    @Test
    fun `shows a timed test that is already running`() {
        // given
        timedTests.setState(state = TimedTestState.Running(test = activeTest, isRecovered = false))

        // when
        viewModel()

        // then
        assertThat(navigator.pushedEvents).containsExactly(openTest())
    }

    @Test
    fun `shows a timed test picked up after the app was closed`() {
        // given
        viewModel()

        // when
        timedTests.setState(state = TimedTestState.Interrupted(test = activeTest, isRecovered = true))

        // then
        assertThat(navigator.pushedEvents).containsExactly(openTest())
    }

    @Test
    fun `shows a timed test continued after the app was closed`() {
        // given
        viewModel()

        // when
        timedTests.setState(state = TimedTestState.Running(test = activeTest, isRecovered = true))

        // then
        assertThat(navigator.pushedEvents).containsExactly(openTest())
    }

    @Test
    fun `shows the result of a timed test that ended without its screen`() {
        // given
        val result = TimedTestResultFixtures.create()
        timedTests.setState(state = TimedTestState.Finished(result = result))

        // when
        viewModel()

        // then
        assertThat(navigator.pushedEvents).containsExactly(
            NavigationEvent.NavigateTo(
                route = TimedTestRequestFixtures.create(
                    test = result.test,
                    completion = TimedTestCompletion.None,
                ).toRoute(),
            ),
        )
    }

    @Test
    fun `leaves a timed test started from its own screen alone`() {
        // given
        viewModel()

        // when
        timedTests.setState(state = TimedTestState.Running(test = activeTest, isRecovered = false))

        // then
        assertThat(navigator.pushedEvents).isEmpty()
    }

    private fun openTest() = NavigationEvent.NavigateTo(
        route = TimedTestRequestFixtures.create(
            test = activeTest.test,
            completion = activeTest.completion,
        ).toRoute(),
    )

    private fun viewModel() = StudyViewModel(
        tabSelection = tabSelection,
        timedTests = timedTests,
        navigator = navigator,
    )
}
