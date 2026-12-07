//
// This source file is part of the My Heart Counts Android open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package edu.stanford.myheartcounts.dashboard.pastdata

import com.google.common.truth.Truth.assertThat
import edu.stanford.myheartcounts.dashboard.pastdata.ui.PastTimedWalkTestResultsLayout
import edu.stanford.myheartcounts.featureflag.FakeFeatureFlags
import edu.stanford.myheartcounts.featureflag.FeatureFlag
import edu.stanford.myheartcounts.navigation.FakeNavigator
import edu.stanford.myheartcounts.standard.FakeMeasurementUnitsProvider
import edu.stanford.myheartcounts.task.AlwaysAvailableTask
import edu.stanford.myheartcounts.task.FakeEventPerformer
import edu.stanford.myheartcounts.timedtest.FakeTimedTestResultSource
import edu.stanford.myheartcounts.timedtest.TimedTestResultFixtures
import edu.stanford.myheartcounts.timedtest.TimedTestResultRowMapperImpl
import kotlinx.coroutines.test.runTest
import org.grovealliance.core.foundation.FakeTimeProvider
import org.grovealliance.testing.concurrency.MainDispatcherRule
import org.grovealliance.ui.CardRow
import org.grovealliance.ui.GroveSection
import org.grovealliance.ui.GroveSectionList
import org.grovealliance.ui.ItemDisplayRow
import org.junit.Rule
import org.junit.Test
import java.time.Instant
import java.util.UUID

class PastTimedWalkTestResultsViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val source = FakeTimedTestResultSource()
    private val eventPerformer = FakeEventPerformer()
    private val navigator = FakeNavigator()
    private val featureFlags = FakeFeatureFlags()
    private val walk = TimedTestResultFixtures.create(
        id = UUID.fromString("2f0c8e6a-3b1d-4e57-9a0b-6c5d4e3f2a10"),
        start = Instant.parse("2026-01-08T09:00:00Z"),
    )
    private val run = TimedTestResultFixtures.create(
        id = UUID.fromString("9a4b7c2d-1e3f-4a5b-8c6d-7e8f9a0b1c2d"),
        test = TimedTestResultFixtures.twelveMinuteRun,
        start = Instant.parse("2026-01-01T09:00:00Z"),
        distanceInMeters = 2400.0,
    )

    @Test
    fun `lists the results once they are read`() {
        // given
        val viewModel = viewModel()

        // when
        source.setResults(results = Result.success(listOf(walk, run)))

        // then
        assertThat(viewModel.layout().list.value.rows().map { it.key })
            .containsExactly(walk.id.toString(), run.id.toString())
            .inOrder()
    }

    @Test
    fun `offers both tests while the timed tests are available`() {
        // given
        featureFlags.setEnabled(
            flag = FeatureFlag.TimedWalkTest,
            enabled = true,
        )
        source.setResults(results = Result.success(emptyList()))
        val viewModel = viewModel()

        // when
        viewModel.layout().list.value.rows().forEach { it.content.onClick?.invoke() }

        // then
        assertThat(eventPerformer.tasks)
            .containsExactly(AlwaysAvailableTask.SIX_MINUTE_WALK, AlwaysAvailableTask.TWELVE_MINUTE_RUN)
            .inOrder()
    }

    @Test
    fun `offers no tests while the timed tests are unavailable`() {
        // given
        featureFlags.setEnabled(
            flag = FeatureFlag.TimedWalkTest,
            enabled = false,
        )
        source.setResults(results = Result.success(listOf(walk)))

        // when
        val viewModel = viewModel()

        // then
        assertThat(viewModel.layout().list.value.rows().map { it.key }).containsExactly(walk.id.toString())
    }

    @Test
    fun `opens a result and goes back to the list`() {
        // given
        source.setResults(results = Result.success(listOf(walk, run)))
        val viewModel = viewModel()
        val layout = viewModel.layout()

        // when
        layout.list.value.rows().last().content.onClick?.invoke()
        val opened = layout.details.value
        layout.onBack()

        // then
        assertThat(opened?.rows()?.map { it.content.label })
            .containsExactlyElementsIn(
                TimedTestResultRowMapperImpl(
                    timeProvider = FakeTimeProvider(),
                    unitsProvider = FakeMeasurementUnitsProvider(),
                ).map(result = run).map { it.content.label },
            )
            .inOrder()
        assertThat(layout.details.value).isNull()
    }

    @Test
    fun `closes a result that is no longer stored`() {
        // given
        source.setResults(results = Result.success(listOf(walk, run)))
        val viewModel = viewModel()
        viewModel.layout().list.value.rows().first().content.onClick?.invoke()

        // when
        source.setResults(results = Result.success(listOf(run)))

        // then
        assertThat(viewModel.layout().details.value).isNull()
    }

    @Test
    fun `closes the open result when the results cannot be read`() = runTest {
        // given
        source.setResults(results = Result.success(listOf(walk, run)))
        val viewModel = viewModel()
        viewModel.layout().list.value.rows().first().content.onClick?.invoke()

        // when
        source.setResults(results = Result.failure(IllegalStateException("unreadable")))
        val error = viewModel.screen.state.value as PastTimedWalkTestResultsScreenState.Error
        source.setResults(results = Result.success(listOf(walk, run)))
        error.layout.primaryButton.action()

        // then
        assertThat(viewModel.layout().details.value).isNull()
    }

    @Test
    fun `reads the results again when retried`() = runTest {
        // given
        source.setResults(results = Result.failure(IllegalStateException("unreadable")))
        val viewModel = viewModel()
        val error = viewModel.screen.state.value as PastTimedWalkTestResultsScreenState.Error
        source.setResults(results = Result.success(listOf(walk)))

        // when
        error.layout.primaryButton.action()

        // then
        assertThat(source.reads).isEqualTo(2)
        assertThat(viewModel.layout().list.value.rows().map { it.key }).containsExactly(walk.id.toString())
    }

    private fun PastTimedWalkTestResultsViewModel.layout(): PastTimedWalkTestResultsLayout =
        (screen.state.value as PastTimedWalkTestResultsScreenState.Content).layout

    @Suppress("UNCHECKED_CAST")
    private fun GroveSectionList.rows(): List<CardRow<ItemDisplayRow>> = sections
        .flatMap { it.elements }
        .filterIsInstance<GroveSection.Element.Card>()
        .flatMap { it.rows } as List<CardRow<ItemDisplayRow>>

    private fun viewModel() = PastTimedWalkTestResultsViewModel(
        source = source,
        eventPerformer = eventPerformer,
        navigator = navigator,
        featureFlags = featureFlags,
        mapper = PastTimedWalkTestResultsMapperImpl(
            resultMapper = TimedTestResultRowMapperImpl(
                timeProvider = FakeTimeProvider(),
                unitsProvider = FakeMeasurementUnitsProvider(),
            ),
        ),
    )
}
