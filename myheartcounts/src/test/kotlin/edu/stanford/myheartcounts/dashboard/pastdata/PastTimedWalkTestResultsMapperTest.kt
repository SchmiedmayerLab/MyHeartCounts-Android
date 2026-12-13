//
// This source file is part of the My Heart Counts Android open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package edu.stanford.myheartcounts.dashboard.pastdata

import com.google.common.truth.Truth.assertThat
import edu.stanford.myheartcounts.MHCStrings
import edu.stanford.myheartcounts.dashboard.pastdata.ui.PastTimedWalkTestResultsLayout
import edu.stanford.myheartcounts.standard.FakeMeasurementUnitsProvider
import edu.stanford.myheartcounts.task.AlwaysAvailableTask
import edu.stanford.myheartcounts.timedtest.TimedTestResult
import edu.stanford.myheartcounts.timedtest.TimedTestResultFixtures
import edu.stanford.myheartcounts.timedtest.TimedTestResultRowMapperImpl
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import org.grovealliance.core.foundation.FakeTimeProvider
import org.grovealliance.ui.ActionSource
import org.grovealliance.ui.GroveSection
import org.grovealliance.ui.GroveSectionList
import org.grovealliance.ui.StringResource
import org.grovealliance.ui.groveAppBar
import org.junit.Test
import java.time.Instant
import java.util.UUID

@OptIn(ExperimentalCoroutinesApi::class)
class PastTimedWalkTestResultsMapperTest {

    private val pushedActions = mutableListOf<PastTimedWalkTestResultsAction>()
    private val actionSink = ActionSource<PastTimedWalkTestResultsAction> { pushedActions.add(it) }
        .sink<PastTimedWalkTestResultsAction>()
    private val results = MutableStateFlow<List<TimedTestResult>>(emptyList())
    private val open = MutableStateFlow<TimedTestResult?>(null)
    private val scope = CoroutineScope(UnconfinedTestDispatcher())
    private val resultMapper = TimedTestResultRowMapperImpl(
        timeProvider = FakeTimeProvider(),
        unitsProvider = FakeMeasurementUnitsProvider(),
    )
    private val mapper = PastTimedWalkTestResultsMapperImpl(resultMapper = resultMapper)
    private val walk = TimedTestResultFixtures.create(
        id = UUID.fromString("2f0c8e6a-3b1d-4e57-9a0b-6c5d4e3f2a10"),
        start = Instant.parse("2026-01-08T09:00:00Z"),
    )

    @Test
    fun `offers both tests above the results while tests can be taken`() {
        // given
        results.value = listOf(walk)

        // when
        val list = layout(canTakeTests = true).list.value

        // then
        assertThat(list.sections.map { it.key }).containsExactly("new-test", "past-tests").inOrder()
        assertThat(list.section(key = "new-test").cardRowKeys())
            .containsExactly(AlwaysAvailableTask.SIX_MINUTE_WALK.name, AlwaysAvailableTask.TWELVE_MINUTE_RUN.name)
            .inOrder()
    }

    @Test
    fun `lists only the results while no test can be taken`() {
        // given
        results.value = listOf(walk)

        // when
        val list = layout(canTakeTests = false).list.value

        // then
        assertThat(list.sections.map { it.key }).containsExactly("past-tests")
        assertThat(list.section(key = "past-tests").cardRowKeys()).containsExactly(walk.id.toString())
    }

    @Test
    fun `says so when there are no results`() {
        // when
        val list = layout(canTakeTests = false).list.value

        // then
        assertThat(list.section(key = "past-tests").elements.map { it.key }).containsExactly("empty")
    }

    @Test
    fun `shows the details of the open result`() {
        // given
        results.value = listOf(walk)
        val layout = layout(canTakeTests = false)

        // when
        open.value = walk

        // then
        val rows = layout.details.value?.sections?.flatMap { it.cardRowKeys() }
        assertThat(rows).containsExactlyElementsIn(resultMapper.map(result = walk).map { it.key }).inOrder()
    }

    @Test
    fun `titles the list with the screen's title`() {
        // when
        val appBar = mapper.mapAppBar(
            open = null,
            actionSink = actionSink,
        )

        // then
        assertThat(appBar.title).isEqualTo(groveAppBar { title(MHCStrings.heart_health_past_results) }.title)
    }

    @Test
    fun `titles the open result with its test`() {
        // when
        val appBar = mapper.mapAppBar(
            open = walk,
            actionSink = actionSink,
        )

        // then
        assertThat(appBar.title)
            .isEqualTo(groveAppBar { title(StringResource(MHCStrings.always_available_six_minute_walk_title)) }.title)
    }

    private fun layout(canTakeTests: Boolean): PastTimedWalkTestResultsLayout = mapper.map(
        input = PastTimedWalkTestResultsInput(
            results = results,
            open = open,
            canTakeTests = canTakeTests,
            scope = scope,
            actionSink = actionSink,
        ),
    )

    private fun GroveSectionList.section(key: String) = sections.single { it.key == key }

    private fun GroveSection.cardRowKeys() = elements
        .filterIsInstance<GroveSection.Element.Card>()
        .flatMap { card -> card.rows.map { it.key } }
}
