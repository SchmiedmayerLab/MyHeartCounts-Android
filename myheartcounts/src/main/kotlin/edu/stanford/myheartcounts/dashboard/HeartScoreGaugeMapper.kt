//
// This source file is part of the My Heart Counts Android open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package edu.stanford.myheartcounts.dashboard

import edu.stanford.myheartcounts.MHCStrings
import edu.stanford.myheartcounts.dashboard.ui.Gauge
import edu.stanford.myheartcounts.ui.MHCColors
import org.grovealliance.ui.StringResource
import org.grovealliance.ui.theme.ColorToken
import java.text.NumberFormat

/**
 * Shows heart health scores, from `0` to `1`, as points out of 100 and on gauges.
 */
interface HeartScoreGaugeMapper {

    /**
     * The large gauge of the overall [score], from 0 to 100; grey and without a value while there
     * is no score. A [note] takes the place of the labels of the gauge's ends.
     */
    fun mapOverall(score: Double?, note: StringResource?): Gauge

    /**
     * [score] as points out of 100, or a dash while there is no score.
     */
    fun mapScoreText(score: Double?): StringResource

    /**
     * The colors of a gauge showing [score]: red to green, or a single grey while there is no score.
     */
    fun mapColors(score: Double?): List<ColorToken>
}

/**
 * Default [HeartScoreGaugeMapper] implementation.
 */
class HeartScoreGaugeMapperImpl : HeartScoreGaugeMapper {

    override fun mapOverall(score: Double?, note: StringResource?) = Gauge(
        progress = score?.toFloat(),
        colors = mapColors(score = score),
        lineWidth = Gauge.defaultLineWidth * LARGE_LINE_WIDTH,
        size = Gauge.Size.Large,
        label = Gauge.Label(
            value = mapScoreText(score = score),
            caption = note?.let { Gauge.Caption.Description(text = it) } ?: Gauge.Caption.Range(
                minimum = StringResource(NumberFormat.getIntegerInstance().format(0)),
                maximum = StringResource(NumberFormat.getIntegerInstance().format(SCORE_SCALE)),
            ),
        ),
    )

    override fun mapScoreText(score: Double?): StringResource = if (score == null) {
        StringResource(MHCStrings.heart_health_no_score)
    } else {
        StringResource(NumberFormat.getIntegerInstance().format((score * SCORE_SCALE).toInt()))
    }

    override fun mapColors(score: Double?): List<ColorToken> =
        if (score == null) listOf(ColorToken.Outline) else MHCColors.redToGreen

    private companion object {
        /**
         * The points a full score is shown as.
         */
        const val SCORE_SCALE = 100

        /**
         * The thickness of the overall gauge, relative to Grove's default gauge thickness.
         */
        const val LARGE_LINE_WIDTH = 2f
    }
}
