//
// This source file is part of the My Heart Counts Android open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

@file:Suppress("detekt:MagicNumber")

package edu.stanford.myheartcounts.account.overview.kittenmode.ui

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.withTransform
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.sin

/**
 * A penguin drawn in code, which waddles on feet of its own.
 *
 * @property kind which penguin it is
 */
data class DrawnPenguin(
    val kind: Kind,
) {
    private val plumage get() = if (kind == Kind.Chick) CHICK_PLUMAGE else BACK

    /**
     * The penguins that can be drawn.
     */
    enum class Kind {
        /**
         * A grown-up with a white, heart-shaped face.
         */
        Classic,

        /**
         * A grey, fluffy chick.
         */
        Chick,

        /**
         * An emperor penguin: a black head with golden ear patches and a pale golden chest.
         */
        Emperor,

        /**
         * A gentoo penguin: a black head with a white band over the crown and a bright orange beak.
         */
        Gentoo,

        /**
         * A rockhopper penguin: a black head with spiky yellow crests over red eyes.
         */
        Rockhopper,
    }

    /**
     * Draws the penguin around the origin, facing right, at [phase] of its stride.
     */
    fun draw(scope: DrawScope, phase: Float) = with(scope) {
        withTransform({
            translate(top = -abs(sin(phase)) * 5)
            // Rocking from foot to foot is what makes it a waddle.
            rotate(degrees = sin(phase) * 11, pivot = Offset.Zero)
        }) {
            drawFoot(x = 2f, swing = sin(phase - 0.4f), isFar = true)
            drawFlipper(x = 22f, tilt = 58f, phase = phase + PI.toFloat(), isFar = true)
            drawBody()
            drawFoot(x = -6f, swing = -sin(phase), isFar = false)
            drawHead()
            drawFlipper(x = -6f, tilt = 24f, phase = phase, isFar = false)
        }
    }

    /**
     * Draws a foot; [swing] goes from -1, reaching back, to 1, reaching forward.
     */
    private fun DrawScope.drawFoot(x: Float, swing: Float, isFar: Boolean) {
        withTransform({
            translate(left = x + swing * 9, top = 46 - max(0f, swing) * 4)
            rotate(degrees = -swing * 16, pivot = Offset.Zero)
        }) {
            val foot = roundedRect(x = -7f, y = -4f, width = 25f, height = 10f, radius = 5f)
            drawPath(path = foot, color = BEAK)
            if (isFar) {
                drawPath(path = foot, color = Color.Black.copy(alpha = 0.18f))
            }
        }
    }

    /**
     * Draws a flipper held [tilt] degrees forward of straight down, for balance.
     */
    private fun DrawScope.drawFlipper(x: Float, tilt: Float, phase: Float, isFar: Boolean) {
        withTransform({
            translate(left = x, top = -8f)
            rotate(degrees = -tilt - sin(phase) * 22, pivot = Offset.Zero)
        }) {
            val flipper = Path().apply {
                moveTo(x = -6f, y = -3f)
                quadraticTo(x1 = -15f, y1 = 20f, x2 = -8f, y2 = 38f)
                quadraticTo(x1 = 9f, y1 = 18f, x2 = 6f, y2 = -3f)
                close()
            }
            drawPath(path = flipper, color = plumage)
            if (isFar) {
                drawPath(path = flipper, color = Color.White.copy(alpha = 0.12f))
            }
        }
    }

    private fun DrawScope.drawBody() {
        val body = oval(x = -35f, y = -36f, width = 70f, height = 86f)
        drawPath(path = body, color = plumage)
        clipPath(path = body) {
            drawPath(
                path = oval(x = -10f, y = -22f, width = 56f, height = 74f),
                color = if (kind == Kind.Chick) CHICK_BELLY else BELLY,
            )
            if (kind == Kind.Emperor) {
                drawPath(path = oval(x = -2f, y = -30f, width = 46f, height = 30f), color = EMPEROR_CHEST)
            }
        }
    }

    private fun DrawScope.drawHead() {
        withTransform({ translate(left = 6f, top = -40f) }) {
            if (kind == Kind.Chick) {
                drawTuft()
            }
            val head = oval(x = -29f, y = -27f, width = 58f, height = 54f)
            drawPath(path = head, color = plumage)
            when (kind) {
                Kind.Classic, Kind.Chick -> drawFace(head = head)
                Kind.Emperor -> drawEarPatches(head = head)
                Kind.Gentoo -> drawCrownBand(head = head)
                Kind.Rockhopper -> drawCrests()
            }

            drawEyes()
            drawBeak()
        }
    }

    /**
     * Draws the eyes, ringed where the face around them is dark, and the blushing cheeks below them.
     */
    private fun DrawScope.drawEyes() {
        val ring = when (kind) {
            Kind.Classic, Kind.Chick -> null
            Kind.Emperor, Kind.Gentoo -> BELLY
            Kind.Rockhopper -> ROCKHOPPER_EYE
        }
        for (x in listOf(-1f, 20f)) {
            ring?.let { drawPath(path = oval(x = x - 6.5f, y = -10f, width = 13f, height = 14f), color = it) }
            drawPath(path = oval(x = x - 4.5f, y = -8f, width = 9f, height = 10f), color = Color.Black)
            drawPath(path = oval(x = x - 0.5f, y = -7f, width = 3.2f, height = 3.2f), color = Color.White)
        }
        for (x in listOf(-9f, 26f)) {
            drawPath(path = oval(x = x - 5, y = 3f, width = 10f, height = 6f), color = CHEEKS)
        }
    }

    private fun DrawScope.drawBeak() {
        val beak = Path().apply {
            moveTo(x = 3f, y = 3f)
            quadraticTo(x1 = 10f, y1 = 0f, x2 = 18f, y2 = 3f)
            quadraticTo(x1 = 17f, y1 = 10f, x2 = 10f, y2 = 13f)
            quadraticTo(x1 = 4f, y1 = 10f, x2 = 3f, y2 = 3f)
            close()
        }
        when (kind) {
            Kind.Classic, Kind.Chick -> drawPath(path = beak, color = BEAK)
            Kind.Emperor -> {
                drawPath(path = beak, color = BACK)
                drawLine(
                    color = EMPEROR_GOLD,
                    start = Offset(x = 6f, y = 7f),
                    end = Offset(x = 15f, y = 6f),
                    strokeWidth = 2.5f,
                    cap = StrokeCap.Round,
                )
            }
            Kind.Gentoo, Kind.Rockhopper -> drawPath(path = beak, color = GENTOO_BEAK)
        }
    }

    /**
     * Draws the golden patches on both sides of an emperor penguin's head.
     */
    private fun DrawScope.drawEarPatches(head: Path) {
        clipPath(path = head) {
            drawPath(path = oval(x = -38f, y = -10f, width = 28f, height = 40f), color = EMPEROR_GOLD)
            drawPath(path = oval(x = 24f, y = -6f, width = 18f, height = 36f), color = EMPEROR_GOLD)
        }
    }

    /**
     * Draws the spiky yellow crests starting above the eyes and sweeping back past the head.
     */
    private fun DrawScope.drawCrests() {
        val crests = Path().apply {
            for (startX in listOf(-6f, 15f)) {
                for ((endX, endY) in listOf(-34f to -30f, -36f to -20f, -32f to -10f)) {
                    moveTo(x = startX, y = -15f)
                    quadraticTo(x1 = startX - 14f, y1 = -20f, x2 = endX + startX * 0.3f, y2 = endY)
                }
            }
        }
        drawPath(path = crests, color = ROCKHOPPER_CREST, style = Stroke(width = 3f, cap = StrokeCap.Round))
    }

    /**
     * Draws the white band reaching over a gentoo penguin's crown from one eye to the other.
     */
    private fun DrawScope.drawCrownBand(head: Path) {
        val band = Path().apply {
            moveTo(x = -5f, y = -12f)
            quadraticTo(x1 = 9f, y1 = -27f, x2 = 24f, y2 = -12f)
        }
        clipPath(path = head) {
            drawPath(path = band, color = BELLY, style = Stroke(width = 7f, cap = StrokeCap.Round))
        }
    }

    private fun DrawScope.drawTuft() {
        val tuft = Path().apply {
            for ((x, tip) in listOf(-7f to -13f, 0f to -3f, 7f to 7f)) {
                moveTo(x = x, y = -22f)
                quadraticTo(x1 = x, y1 = -31f, x2 = tip, y2 = -36f)
            }
        }
        drawPath(path = tuft, color = plumage, style = Stroke(width = 4f, cap = StrokeCap.Round))
    }

    /**
     * Draws the white, heart-shaped face.
     */
    private fun DrawScope.drawFace(head: Path) {
        clipPath(path = head) {
            drawPath(path = oval(x = -15f, y = -15f, width = 28f, height = 34f), color = BELLY)
            drawPath(path = oval(x = 6f, y = -15f, width = 28f, height = 34f), color = BELLY)
            drawPath(path = oval(x = -12f, y = 2f, width = 42f, height = 30f), color = BELLY)
        }
    }

    private fun oval(x: Float, y: Float, width: Float, height: Float) = Path().apply {
        addOval(oval = Rect(left = x, top = y, right = x + width, bottom = y + height))
    }

    private fun roundedRect(x: Float, y: Float, width: Float, height: Float, radius: Float) = Path().apply {
        addRoundRect(
            roundRect = RoundRect(
                rect = Rect(left = x, top = y, right = x + width, bottom = y + height),
                cornerRadius = CornerRadius(x = radius, y = radius),
            ),
        )
    }

    private companion object {
        val BACK = Color(red = 0.13f, green = 0.15f, blue = 0.20f)
        val BELLY = Color(red = 0.98f, green = 0.97f, blue = 0.94f)
        val BEAK = Color(red = 0.96f, green = 0.58f, blue = 0.16f)
        val CHICK_PLUMAGE = Color(red = 0.55f, green = 0.58f, blue = 0.62f)
        val CHICK_BELLY = Color(red = 0.86f, green = 0.87f, blue = 0.87f)
        val CHEEKS = Color(red = 0.98f, green = 0.62f, blue = 0.62f, alpha = 0.7f)
        val EMPEROR_GOLD = Color(red = 0.98f, green = 0.70f, blue = 0.20f)
        val EMPEROR_CHEST = Color(red = 1f, green = 0.92f, blue = 0.66f)
        val GENTOO_BEAK = Color(red = 1f, green = 0.40f, blue = 0.12f)
        val ROCKHOPPER_CREST = Color(red = 1f, green = 0.84f, blue = 0.10f)
        val ROCKHOPPER_EYE = Color(red = 0.85f, green = 0.12f, blue = 0.14f)
    }
}
