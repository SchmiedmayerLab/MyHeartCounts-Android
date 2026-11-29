//
// This source file is part of the My Heart Counts Android open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

@file:Suppress("detekt:MagicNumber")

package edu.stanford.myheartcounts.account.overview.kittenmode.ui

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.withTransform
import java.util.UUID
import kotlin.math.PI
import kotlin.time.Duration
import kotlin.time.DurationUnit

/**
 * One critter's run across the screen. Everything random is decided up front, so that drawing
 * depends only on the time since the run started.
 *
 * @property id identifies the run
 * @property look what runs
 * @property scale the size relative to the critter's usual length of about 130 dp
 * @property track how far down the screen it runs, from 0 to 1
 * @property runsRight whether it runs from the left edge to the right one
 * @property duration the time from one side of the screen to the other
 * @property cadence strides per second
 */
data class Critter(
    val id: UUID,
    val look: Look,
    val scale: Float,
    val track: Float,
    val runsRight: Boolean,
    val duration: Duration,
    val cadence: Float,
) {

    /**
     * What a critter looks like.
     */
    sealed interface Look {

        /**
         * A kitten drawn in code.
         */
        data class Kitten(val kitten: DrawnKitten) : Look

        /**
         * A red panda drawn in code.
         */
        data class RedPanda(val redPanda: DrawnRedPanda) : Look

        /**
         * A penguin drawn in code.
         */
        data class Penguin(val penguin: DrawnPenguin) : Look

        /**
         * A grown-up [parent] penguin leading a line of [chicks] waddling behind it.
         */
        data class PenguinFamily(
            val parent: DrawnPenguin,
            val chicks: Int,
        ) : Look
    }

    /**
     * Draws the critter [elapsed] into its run.
     */
    fun draw(
        scope: DrawScope,
        elapsed: Duration,
    ) = with(scope) {
        val seconds = elapsed.toDouble(DurationUnit.SECONDS).toFloat()
        val runSeconds = duration.toDouble(DurationUnit.SECONDS).toFloat()
        val pixelsPerDp = density
        val width = size.width / pixelsPerDp
        val height = size.height / pixelsPerDp
        // Starting and ending the run this far beyond the edges keeps a whole family off screen.
        val margin = (90f + trailingLength()) * scale
        val distance = (width + 2 * margin) * seconds / runSeconds - margin
        val phase = seconds * cadence * 2 * PI.toFloat()

        withTransform({
            scale(scaleX = pixelsPerDp, scaleY = pixelsPerDp, pivot = Offset.Zero)
            translate(left = if (runsRight) distance else width - distance, top = height * track)
            scale(scaleX = if (runsRight) scale else -scale, scaleY = scale, pivot = Offset.Zero)
        }) {
            drawShadow { drawLook(phase = phase) }
            drawLook(phase = phase)
        }
    }

    /**
     * Keeps pale critters visible on a pale background.
     */
    private fun DrawScope.drawShadow(draw: DrawScope.() -> Unit) {
        val shadow = Paint().apply { colorFilter = ColorFilter.tint(color = Color.Black.copy(alpha = 0.4f)) }
        drawIntoCanvas { canvas ->
            canvas.saveLayer(bounds = SHADOW_BOUNDS, paint = shadow)
            withTransform({ translate(top = 2f) }) { draw() }
            canvas.restore()
        }
    }

    private fun DrawScope.drawLook(phase: Float) {
        when (look) {
            is Look.Kitten -> look.kitten.draw(scope = this, phase = phase)
            is Look.RedPanda -> look.redPanda.draw(scope = this, phase = phase)
            is Look.Penguin -> look.penguin.draw(scope = this, phase = phase)
            is Look.PenguinFamily -> drawPenguinFamily(family = look, phase = phase)
        }
    }

    /**
     * Draws the chicks behind their parent, each smaller and a step out of time with the one ahead.
     */
    private fun DrawScope.drawPenguinFamily(family: Look.PenguinFamily, phase: Float) {
        for (index in family.chicks downTo 1) {
            withTransform({
                translate(left = -CHICK_SPACING * index)
                scale(scaleX = CHICK_SCALE, scaleY = CHICK_SCALE, pivot = PENGUIN_FEET)
            }) {
                CHICK.draw(scope = this, phase = phase + index * 1.3f)
            }
        }
        family.parent.draw(scope = this, phase = phase)
    }

    private fun trailingLength() = when (look) {
        is Look.PenguinFamily -> CHICK_SPACING * look.chicks
        is Look.Kitten, is Look.RedPanda, is Look.Penguin -> 0f
    }

    private companion object {
        const val CHICK_SPACING = 62f
        const val CHICK_SCALE = 0.6f
        val PENGUIN_FEET = Offset(x = 0f, y = 50f)
        val CHICK = DrawnPenguin(kind = DrawnPenguin.Kind.Chick)
        val SHADOW_BOUNDS = Rect(
            left = -200f,
            top = -200f,
            right = 200f,
            bottom = 200f,
        )
    }
}
