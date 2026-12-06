//
// This source file is part of the My Heart Counts Android open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package edu.stanford.myheartcounts.timedtest

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.DirectionsRun
import androidx.compose.material.icons.automirrored.filled.DirectionsWalk
import com.google.common.truth.Truth.assertThat
import edu.stanford.myheartcounts.MHCStrings
import edu.stanford.myheartcounts.standard.FakeMeasurementUnitsProvider
import edu.stanford.myheartcounts.standard.MeasurementUnits
import org.grovealliance.core.foundation.FakeTimeProvider
import org.grovealliance.ui.ImageResource
import org.grovealliance.ui.StringResource
import org.junit.After
import org.junit.Before
import org.junit.Test
import java.util.Locale

class TimedTestResultRowMapperTest {

    private val defaultLocale = Locale.getDefault()
    private val unitsProvider = FakeMeasurementUnitsProvider()
    private val mapper = TimedTestResultRowMapperImpl(
        timeProvider = FakeTimeProvider(),
        unitsProvider = unitsProvider,
    )

    @Before
    fun setup() {
        Locale.setDefault(Locale.US)
    }

    @After
    fun teardown() {
        Locale.setDefault(defaultLocale)
    }

    @Test
    fun `shows the distance in the participant's units`() {
        // given
        val result = TimedTestResultFixtures.create(distanceInMeters = 1_000.0)

        // when
        val metric = value(result = result, label = MHCStrings.timed_test_result_distance)
        unitsProvider.setUnits(units = MeasurementUnits.US)
        val imperial = value(result = result, label = MHCStrings.timed_test_result_distance)

        // then
        assertThat(metric).isEqualTo(StringResource(MHCStrings.timed_test_result_meters, "1,000"))
        assertThat(imperial).isEqualTo(StringResource(MHCStrings.timed_test_result_feet, "3,281"))
    }

    @Test
    fun `estimates the aerobic fitness of runs that are long enough`() {
        // given
        val run = TimedTestResultFixtures.create(test = TimedTestResultFixtures.twelveMinuteRun, distanceInMeters = 2_400.0)

        // when
        val estimates = listOf(
            run,
            run.copy(distanceInMeters = 400.0),
            TimedTestResultFixtures.create(distanceInMeters = 2_400.0),
        ).map { value(result = it, label = MHCStrings.timed_test_result_vo2_max) }

        // then
        assertThat(estimates)
            .containsExactly(StringResource(MHCStrings.timed_test_result_vo2_max_value, "42.4"), null, null)
            .inOrder()
    }

    @Test
    fun `shows a walking or a running person`() {
        // when
        val walk = mapper.mapIcon(test = TimedTestResultFixtures.sixMinuteWalk)
        val run = mapper.mapIcon(test = TimedTestResultFixtures.twelveMinuteRun)

        // then
        assertThat(walk).isEqualTo(ImageResource(image = Icons.AutoMirrored.Filled.DirectionsWalk))
        assertThat(run).isEqualTo(ImageResource(image = Icons.AutoMirrored.Filled.DirectionsRun))
    }

    private fun value(result: TimedTestResult, label: Int): StringResource? =
        mapper.map(result = result).firstOrNull { it.content.label == StringResource(label) }?.content?.value
}
