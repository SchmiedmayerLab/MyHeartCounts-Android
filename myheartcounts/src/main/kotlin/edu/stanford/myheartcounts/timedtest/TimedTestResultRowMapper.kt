//
// This source file is part of the My Heart Counts Android open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package edu.stanford.myheartcounts.timedtest

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.DirectionsRun
import androidx.compose.material.icons.automirrored.filled.DirectionsWalk
import edu.stanford.myheartcounts.MHCStrings
import edu.stanford.myheartcounts.model.HealthUnit
import edu.stanford.myheartcounts.standard.MeasurementUnits
import edu.stanford.myheartcounts.standard.MeasurementUnitsProvider
import edu.stanford.myheartcounts.task.AlwaysAvailableTask
import org.grovealliance.core.foundation.TimeProvider
import org.grovealliance.studydefinition.TimedWalkingTestConfiguration
import org.grovealliance.ui.CardRow
import org.grovealliance.ui.ImageResource
import org.grovealliance.ui.ItemDisplayRow
import org.grovealliance.ui.StringResource
import java.text.NumberFormat
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale

/**
 * Builds the name of a timed test and the rows describing its result.
 */
interface TimedTestResultRowMapper {

    /**
     * The name of [test].
     */
    fun mapTitle(test: TimedWalkingTestConfiguration): StringResource

    /**
     * The icon of [test]: a walking or a running person.
     */
    fun mapIcon(test: TimedWalkingTestConfiguration): ImageResource

    /**
     * When [result]'s test started, as a short date, followed by the time if [includesTime].
     */
    fun mapDate(
        result: TimedTestResult,
        includesTime: Boolean,
    ): StringResource

    /**
     * The date, steps and distance of [result], and the aerobic fitness estimated from a run.
     */
    fun map(result: TimedTestResult): List<CardRow<ItemDisplayRow>>
}

/**
 * Default [TimedTestResultRowMapper] implementation.
 */
class TimedTestResultRowMapperImpl(
    private val timeProvider: TimeProvider,
    private val unitsProvider: MeasurementUnitsProvider,
) : TimedTestResultRowMapper {

    override fun mapTitle(test: TimedWalkingTestConfiguration): StringResource =
        AlwaysAvailableTask.entries.firstOrNull { it.timedTest == test }
            ?.let { StringResource(it.titleId) }
            ?: StringResource(test.displayTitle)

    override fun mapIcon(test: TimedWalkingTestConfiguration): ImageResource = ImageResource(
        image = when (test.kind) {
            TimedWalkingTestConfiguration.Kind.WALKING -> Icons.AutoMirrored.Filled.DirectionsWalk
            TimedWalkingTestConfiguration.Kind.RUNNING -> Icons.AutoMirrored.Filled.DirectionsRun
        },
    )

    override fun map(result: TimedTestResult): List<CardRow<ItemDisplayRow>> = listOfNotNull(
        row(
            label = MHCStrings.timed_test_result_date,
            value = mapDate(
                result = result,
                includesTime = true,
            ),
        ),
        row(
            label = MHCStrings.timed_test_result_steps,
            value = StringResource(number(value = result.steps.toDouble())),
        ),
        row(
            label = MHCStrings.timed_test_result_distance,
            value = distance(meters = result.distanceInMeters),
        ),
        maximalOxygenUptake(result = result)?.let {
            row(
                label = MHCStrings.timed_test_result_vo2_max,
                value = StringResource(
                    MHCStrings.timed_test_result_vo2_max_value,
                    number(
                        value = it,
                        decimals = 1,
                    ),
                ),
            )
        },
    )

    private fun row(@StringRes label: Int, value: StringResource) = CardRow(
        key = label.toString(),
        content = ItemDisplayRow(
            leadingImage = null,
            label = StringResource(label),
            value = value,
        ),
    )

    override fun mapDate(
        result: TimedTestResult,
        includesTime: Boolean,
    ): StringResource = StringResource(
        when {
            includesTime -> DateTimeFormatter.ofLocalizedDateTime(FormatStyle.SHORT)
            else -> DateTimeFormatter.ofLocalizedDate(FormatStyle.SHORT)
        }
            .withLocale(Locale.getDefault())
            .withZone(timeProvider.currentZone())
            .format(result.start),
    )

    private fun distance(meters: Double): StringResource = when (unitsProvider.currentUnits.height) {
        MeasurementUnits.Height.Centimetres -> StringResource(MHCStrings.timed_test_result_meters, number(value = meters))
        MeasurementUnits.Height.FeetAndInches -> StringResource(
            MHCStrings.timed_test_result_feet,
            number(value = HealthUnit.Meter.convert(value = meters, target = HealthUnit.Foot) ?: 0.0),
        )
    }

    /**
     * The maximal oxygen uptake estimated from a run, or `null` when the distance is too short for it.
     */
    private fun maximalOxygenUptake(result: TimedTestResult): Double? =
        ((result.distanceInMeters - DISTANCE_OFFSET) / DISTANCE_PER_UNIT)
            .takeIf { it > 0 && result.test.kind == TimedWalkingTestConfiguration.Kind.RUNNING }

    private fun number(value: Double, decimals: Int = 0): String = NumberFormat.getNumberInstance(Locale.getDefault())
        .apply { maximumFractionDigits = decimals }
        .format(value)

    private companion object {
        const val DISTANCE_OFFSET = 504.9
        const val DISTANCE_PER_UNIT = 44.73
    }
}
