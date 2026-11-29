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
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.withTransform
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/**
 * A kitten drawn in code, which gallops on legs of its own.
 *
 * @property coat the colours and markings of its fur
 * @property eyes the colours of its eyes
 * @property isTiny whether it is a very young kitten, with a small body and short legs under a
 *   head of full size
 */
data class DrawnKitten(
    val coat: Coat,
    val eyes: Eyes,
    val isTiny: Boolean,
) {

    /**
     * A kitten's fur.
     *
     * @property fur the base colour
     * @property points darker ears, face, legs and tail, as on a Siamese
     * @property stripes tabby stripes on the back, forehead and tail
     * @property patches patches as on a calico
     * @property hasBib a white chest, muzzle and paws, as on a tuxedo cat
     * @property hasGloves white paws only, as on a Birman
     */
    data class Coat(
        val fur: Color,
        val points: Color?,
        val stripes: Color?,
        val patches: Patches?,
        val hasBib: Boolean,
        val hasGloves: Boolean,
    )

    /**
     * The colours of a kitten's eyes, the [left] and the [right] one as drawn facing right; they
     * differ on an odd-eyed kitten.
     */
    data class Eyes(
        val left: Color,
        val right: Color,
    )

    /**
     * Calico patches: a [large] one on the back and head, and a [small] one on the flank.
     */
    data class Patches(
        val large: Color,
        val small: Color,
    )

    /**
     * Draws the kitten around the origin, facing right, at [phase] of its stride.
     */
    fun draw(scope: DrawScope, phase: Float) = with(scope) {
        withTransform({
            translate(top = -abs(sin(phase)) * 8)
            rotate(degrees = -cos(phase) * 7, pivot = Offset.Zero)
        }) {
            val frontHip = Offset(x = 20f, y = 8f)
            val backHip = Offset(x = -21f, y = 8f)
            // The far legs trail the near ones a little, as in a gallop.
            val trailingPhase = phase - 0.7f

            val bodyScale = if (isTiny) TINY_BODY_SCALE else 1f
            // Scaling around the paws keeps a tiny kitten standing on the same ground.
            val paws = Offset(x = 0f, y = 30f)

            withTransform({ scale(scaleX = bodyScale, scaleY = bodyScale, pivot = paws) }) {
                drawTail(phase = phase)
                drawLeg(hip = frontHip, swing = sin(trailingPhase), isFar = true)
                drawLeg(hip = backHip, swing = -sin(trailingPhase), isFar = true)
                drawBody()
                drawLeg(hip = frontHip, swing = sin(phase), isFar = false)
                drawLeg(hip = backHip, swing = -sin(phase), isFar = false)
            }
            withTransform({
                translate(left = 36f * bodyScale, top = paws.y + (-16f - paws.y) * bodyScale)
            }) { drawHead() }
        }
    }

    private fun DrawScope.drawTail(phase: Float) {
        val tail = Path().apply {
            moveTo(x = -26f, y = -6f)
            quadraticTo(x1 = -54f, y1 = -4f, x2 = -60f, y2 = -32f + 10 * sin(phase / 2))
        }
        drawPath(path = tail, color = coat.points ?: coat.fur, style = Stroke(width = 9f, cap = StrokeCap.Round))
        coat.stripes?.let { stripes ->
            drawPath(
                path = tail,
                color = stripes,
                style = Stroke(width = 9f, pathEffect = PathEffect.dashPathEffect(intervals = floatArrayOf(4f, 7f))),
            )
        }
    }

    /**
     * Draws a leg hanging from [hip]; [swing] goes from -1, reaching back, to 1, reaching forward.
     */
    private fun DrawScope.drawLeg(hip: Offset, swing: Float, isFar: Boolean) {
        withTransform({
            translate(left = hip.x, top = hip.y)
            rotate(degrees = -swing * 50, pivot = Offset.Zero)
        }) {
            val leg = roundedRect(x = -5.5f, y = -6f, width = 11f, height = 30f, radius = 5.5f)
            drawPath(path = leg, color = coat.points ?: coat.fur)
            if (coat.hasBib || coat.hasGloves) {
                drawPath(path = roundedRect(x = -5.5f, y = 14f, width = 11f, height = 10f, radius = 5f), color = Color.White)
            }
            if (isFar) {
                drawPath(path = leg, color = Color.Black.copy(alpha = 0.2f))
            }
        }
    }

    private fun DrawScope.drawBody() {
        val body = roundedRect(x = -34f, y = -18f, width = 68f, height = 36f, radius = 18f)
        drawPath(path = body, color = coat.fur)
        clipPath(path = body) {
            coat.stripes?.let { stripes ->
                for (x in listOf(-24f, -12f, 0f, 12f)) {
                    drawLine(
                        color = stripes,
                        start = Offset(x = x, y = -20f),
                        end = Offset(x = x - 3, y = 2f),
                        strokeWidth = 5f,
                        cap = StrokeCap.Round,
                    )
                }
            }
            coat.patches?.let { patches ->
                drawPath(path = oval(x = -36f, y = -26f, width = 40f, height = 32f), color = patches.large)
                drawPath(path = oval(x = -12f, y = -2f, width = 20f, height = 16f), color = patches.small)
            }
            if (coat.hasBib) {
                drawPath(path = oval(x = 23f, y = -10f, width = 30f, height = 34f), color = Color.White)
            }
        }
    }

    /**
     * Draws the head around the origin.
     */
    private fun DrawScope.drawHead() {
        drawEar(base = Offset(x = -19f, y = -7f), tip = Offset(x = -17f, y = -31f), end = Offset(x = -3f, y = -17f))
        drawEar(base = Offset(x = 5f, y = -17f), tip = Offset(x = 19f, y = -31f), end = Offset(x = 21f, y = -7f))

        val head = oval(x = -22f, y = -19f, width = 44f, height = 38f)
        drawPath(path = head, color = coat.fur)
        drawFaceMarkings(head = head)

        for ((x, color) in listOf(-8f to eyes.left, 10f to eyes.right)) {
            drawPath(path = oval(x = x - 4.5f, y = -8f, width = 9f, height = 10f), color = color)
            drawPath(path = oval(x = x - 2.5f, y = -7f, width = 5f, height = 8f), color = Color.Black)
            drawPath(path = oval(x = x - 0.5f, y = -6.5f, width = 2.4f, height = 2.4f), color = Color.White)
        }

        val nose = Path().apply {
            moveTo(x = -2f, y = 3f)
            lineTo(x = 4f, y = 3f)
            lineTo(x = 1f, y = 6f)
            close()
        }
        drawPath(path = nose, color = PINK)

        for ((from, to) in listOf(-9f to -27f, 12f to 29f)) {
            drawLine(color = WHISKERS, start = Offset(x = from, y = 6f), end = Offset(x = to, y = 3f), strokeWidth = 0.7f)
            drawLine(color = WHISKERS, start = Offset(x = from, y = 8f), end = Offset(x = to, y = 11f), strokeWidth = 0.7f)
        }
    }

    private fun DrawScope.drawEar(base: Offset, tip: Offset, end: Offset) {
        val ear = Path().apply {
            moveTo(x = base.x, y = base.y)
            lineTo(x = tip.x, y = tip.y)
            lineTo(x = end.x, y = end.y)
            close()
        }
        drawPath(path = ear, color = coat.points ?: coat.patches?.small ?: coat.fur)

        val center = Offset(x = (base.x + tip.x + end.x) / 3, y = (base.y + tip.y + end.y) / 3)
        withTransform({ scale(scaleX = 0.55f, scaleY = 0.55f, pivot = center) }) {
            drawPath(path = ear, color = PINK.copy(alpha = 0.7f))
        }
    }

    private fun DrawScope.drawFaceMarkings(head: Path) {
        clipPath(path = head) {
            coat.points?.let { points ->
                drawPath(path = oval(x = -15f, y = -11f, width = 32f, height = 28f), color = points)
            }
            coat.stripes?.let { stripes ->
                for (x in listOf(-5f, 1f, 7f)) {
                    drawLine(
                        color = stripes,
                        start = Offset(x = x, y = -20f),
                        end = Offset(x = x, y = -11f),
                        strokeWidth = 3f,
                        cap = StrokeCap.Round,
                    )
                }
            }
            coat.patches?.let { patches ->
                drawPath(path = oval(x = -30f, y = -24f, width = 30f, height = 30f), color = patches.large)
            }
            if (coat.hasBib) {
                drawPath(path = oval(x = -11f, y = 0f, width = 24f, height = 22f), color = Color.White)
            }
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
        val PINK = Color(red = 1f, green = 0.18f, blue = 0.33f)
        val WHISKERS = Color(red = 0.56f, green = 0.56f, blue = 0.58f)
        const val TINY_BODY_SCALE = 0.78f
    }
}
