//
// This source file is part of the My Heart Counts Android open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package edu.stanford.myheartcounts.dashboard.score

import com.google.common.truth.Truth.assertThat
import edu.stanford.myheartcounts.dashboard.FakeHeartHealthScoreSource
import edu.stanford.myheartcounts.dashboard.HeartHealthFixtures
import edu.stanford.myheartcounts.dashboard.HeartScoreComponent
import edu.stanford.myheartcounts.dashboard.entry.FakeHeartScoreDataEntry
import edu.stanford.myheartcounts.navigation.FakeNavigator
import edu.stanford.myheartcounts.navigation.MHCRoute
import edu.stanford.myheartcounts.navigation.NavigationEvent
import org.grovealliance.testing.concurrency.MainDispatcherRule
import org.junit.Rule
import org.junit.Test
import java.time.Instant

class HeartHealthScoreViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()
    private val navigator = FakeNavigator()
    private val scoreSource = FakeHeartHealthScoreSource()
    private val dataEntry = FakeHeartScoreDataEntry()
    private val mapper = FakeHeartHealthScoreMapper()

    @Test
    fun `shows the explanation once the scores are known`() {
        // given
        val viewModel = viewModel()

        // when
        supplyScores()

        // then
        assertThat(viewModel.screen.state.value).isInstanceOf(HeartHealthScoreLayoutState.Content::class.java)
    }

    @Test
    fun `opens the details of a factor`() {
        // given
        viewModel()
        supplyScores()

        // when
        push(action = HeartHealthScoreAction.ComponentSelected(component = HeartScoreComponent.Sleep))

        // then
        assertThat(navigator.pushedEvents).containsExactly(
            NavigationEvent.NavigateTo(route = MHCRoute.HeartScoreDetail(component = HeartScoreComponent.Sleep)),
        )
    }

    @Test
    fun `adds data for a factor`() {
        // given
        viewModel()
        supplyScores()

        // when
        push(action = HeartHealthScoreAction.AddDataSelected(component = HeartScoreComponent.Diet))

        // then
        assertThat(dataEntry.addedComponents).containsExactly(HeartScoreComponent.Diet)
    }

    @Test
    fun `closes the explanation`() {
        // given
        viewModel()
        supplyScores()

        // when
        push(action = HeartHealthScoreAction.Close)

        // then
        assertThat(navigator.pushedEvents).containsExactly(NavigationEvent.Close(route = MHCRoute.HeartHealthScore))
    }

    private fun viewModel() = HeartHealthScoreViewModel(
        navigator = navigator,
        scoreSource = scoreSource,
        dataEntry = dataEntry,
        mapper = mapper,
    )

    private fun supplyScores() {
        scoreSource.setScores(
            scores = HeartHealthFixtures.scores(
                overall = null,
                scored = setOf(HeartScoreComponent.Sleep),
                score = 0.8,
                measuredAt = Instant.parse("2026-01-01T08:00:00Z"),
            ),
        )
    }

    private fun push(action: HeartHealthScoreAction) {
        mapper.inputs.last().actionSink.push(action)
    }
}
