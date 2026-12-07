//
// This source file is part of the My Heart Counts Android open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package edu.stanford.myheartcounts.dashboard.pastdata

import edu.stanford.myheartcounts.standard.FakeMeasurementUnitsProvider
import edu.stanford.myheartcounts.timedtest.TimedTestResult
import edu.stanford.myheartcounts.timedtest.TimedTestResultFixtures
import edu.stanford.myheartcounts.timedtest.TimedTestResultRowMapperImpl
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import org.grovealliance.core.foundation.FakeTimeProvider
import org.grovealliance.testing.screenshot.ScreenshotTest
import org.grovealliance.ui.ActionSource
import org.junit.Test
import java.time.Instant
import java.time.ZoneId
import java.util.UUID

class PastTimedWalkTestResultsScreenshotTest : ScreenshotTest() {

    private val walk = TimedTestResultFixtures.create(
        id = UUID.fromString("2f0c8e6a-3b1d-4e57-9a0b-6c5d4e3f2a10"),
        start = Instant.parse("2026-01-08T09:00:00Z"),
    )
    private val run = TimedTestResultFixtures.create(
        id = UUID.fromString("9a4b7c2d-1e3f-4a5b-8c6d-7e8f9a0b1c2d"),
        test = TimedTestResultFixtures.twelveMinuteRun,
        start = Instant.parse("2026-01-01T09:00:00Z"),
        steps = 1_850,
        distanceInMeters = 2_400.0,
    )

    @Test
    fun `PastTimedWalkTestResults screen`() {
        // given
        val layout = layout(
            results = listOf(walk, run),
            open = null,
            canTakeTests = true,
        )

        // when / then
        screenshot { layout.Content() }
    }

    @Test
    fun `PastTimedWalkTestResults details`() {
        // given
        val layout = layout(
            results = listOf(walk, run),
            open = run,
            canTakeTests = true,
        )

        // when / then
        screenshot { layout.Content() }
    }

    @Test
    fun `PastTimedWalkTestResults empty`() {
        // given
        val layout = layout(
            results = emptyList(),
            open = null,
            canTakeTests = false,
        )

        // when / then
        screenshot { layout.Content() }
    }

    private fun layout(
        results: List<TimedTestResult>,
        open: TimedTestResult?,
        canTakeTests: Boolean,
    ) = PastTimedWalkTestResultsMapperImpl(
        resultMapper = TimedTestResultRowMapperImpl(
            timeProvider = FakeTimeProvider().apply { setZone(zone = ZoneId.of("UTC")) },
            unitsProvider = FakeMeasurementUnitsProvider(),
        ),
    ).map(
        input = PastTimedWalkTestResultsInput(
            results = MutableStateFlow(results),
            open = MutableStateFlow(open),
            canTakeTests = canTakeTests,
            scope = CoroutineScope(Dispatchers.Unconfined),
            actionSink = ActionSource<PastTimedWalkTestResultsAction> {}.sink<PastTimedWalkTestResultsAction>(),
        ),
    )
}
