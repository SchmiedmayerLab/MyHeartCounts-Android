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
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.withTransform
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/**
 * A red panda drawn in code, which gallops on legs of its own.
 *
 * @property fur the russet of its back, head and tail
 * @property hasBamboo whether it carries a bamboo stalk in its mouth
 * @property hasCurledTail whether it holds its tail up in an arc over its back
 */
data class DrawnRedPanda(
    val fur: Color,
    val hasBamboo: Boolean,
    val hasCurledTail: Boolean,
) {

    /**
     * Draws the red panda around the origin, facing right, at [phase] of its stride.
     */
    fun draw(scope: DrawScope, phase: Float) = with(scope) {
        withTransform({
            translate(top = -abs(sin(phase)) * 7)
            rotate(degrees = -cos(phase) * 6, pivot = Offset.Zero)
        }) {
            val frontHip = Offset(x = 21f, y = 9f)
            val backHip = Offset(x = -22f, y = 9f)
            // The far legs trail the near ones a little, as in a gallop.
            val trailingPhase = phase - 0.7f

            drawTail(phase = phase)
            drawLeg(hip = frontHip, swing = sin(trailingPhase), isFar = true)
            drawLeg(hip = backHip, swing = -sin(trailingPhase), isFar = true)
            drawBody()
            drawLeg(hip = frontHip, swing = sin(phase), isFar = false)
            drawLeg(hip = backHip, swing = -sin(phase), isFar = false)
            withTransform({ translate(left = 38f, top = -15f) }) { drawHead() }
        }
    }

    private fun DrawScope.drawTail(phase: Float) {
        val tail = Path().apply {
            if (hasCurledTail) {
                moveTo(x = -26f, y = -8f)
                cubicTo(x1 = -62f, y1 = -12f, x2 = -60f, y2 = -58f, x3 = -24f, y3 = -50f + 5 * sin(phase / 2))
            } else {
                moveTo(x = -26f, y = -4f)
                quadraticTo(x1 = -56f, y1 = 4f, x2 = -72f, y2 = -18f + 9 * sin(phase / 2))
            }
        }
        drawPath(path = tail, color = fur, style = Stroke(width = 18f, cap = StrokeCap.Round))
        // The first ring starts clear of the body.
        val rings = PathEffect.dashPathEffect(intervals = floatArrayOf(6f, 8f), phase = 2f)
        drawPath(path = tail, color = MASK.copy(alpha = 0.75f), style = Stroke(width = 18f, pathEffect = rings))
    }

    /**
     * Draws a leg hanging from [hip]; [swing] goes from -1, reaching back, to 1, reaching forward.
     */
    private fun DrawScope.drawLeg(hip: Offset, swing: Float, isFar: Boolean) {
        withTransform({
            translate(left = hip.x, top = hip.y)
            rotate(degrees = -swing * 46, pivot = Offset.Zero)
        }) {
            val leg = roundedRect(x = -6.5f, y = -6f, width = 13f, height = 28f, radius = 6.5f)
            drawPath(path = leg, color = LEGS)
            if (isFar) {
                drawPath(path = leg, color = Color.White.copy(alpha = 0.12f))
            }
        }
    }

    private fun DrawScope.drawBody() {
        val body = roundedRect(x = -36f, y = -20f, width = 72f, height = 39f, radius = 19f)
        drawPath(path = body, color = fur)
        clipPath(path = body) {
            drawPath(path = oval(x = -44f, y = 7f, width = 92f, height = 30f), color = LEGS)
        }
    }

    /**
     * Draws the head around the origin.
     */
    private fun DrawScope.drawHead() {
        drawEar(center = Offset(x = -17f, y = -19f), tilt = -22f)
        drawEar(center = Offset(x = 18f, y = -19f), tilt = 22f)

        val head = oval(x = -25f, y = -22f, width = 51f, height = 43f)
        drawPath(path = head, color = fur)
        drawMask(head = head)

        for (x in listOf(-9f, 11f)) {
            drawPath(path = oval(x = x - 4, y = -7f, width = 8f, height = 9f), color = Color.Black)
            drawPath(path = oval(x = x - 0.5f, y = -6f, width = 2.8f, height = 2.8f), color = Color.White)
        }

        val nose = Path().apply {
            moveTo(x = -3f, y = 5f)
            lineTo(x = 5f, y = 5f)
            lineTo(x = 1f, y = 9f)
            close()
        }
        drawPath(path = nose, color = Color.Black)
        drawPath(path = nose, color = Color.Black, style = Stroke(width = 1.5f, join = StrokeJoin.Round))

        val mouth = Path().apply {
            moveTo(x = -4f, y = 12f)
            quadraticTo(x1 = -1f, y1 = 14f, x2 = 1f, y2 = 11f)
            quadraticTo(x1 = 3f, y1 = 14f, x2 = 6f, y2 = 12f)
        }
        drawPath(path = mouth, color = LEGS, style = Stroke(width = 1f, cap = StrokeCap.Round))

        if (hasBamboo) {
            drawBamboo()
        }
    }

    /**
     * Draws a bamboo stalk held across the mouth, with two leaves at its front end.
     */
    private fun DrawScope.drawBamboo() {
        for ((tilt, color) in listOf(-28f to LEAF_DARK, 22f to LEAF)) {
            withTransform({
                translate(left = 30f, top = 10f)
                rotate(degrees = tilt, pivot = Offset.Zero)
            }) {
                drawPath(path = oval(x = 0f, y = -3.5f, width = 22f, height = 7f), color = color)
            }
        }
        drawLine(
            color = BAMBOO,
            start = Offset(x = -20f, y = 15f),
            end = Offset(x = 32f, y = 9f),
            strokeWidth = 4.5f,
            cap = StrokeCap.Round,
        )
        for (x in listOf(-8f, 14f)) {
            val stalkY = 15f - (x + 20f) * 6f / 52f
            drawLine(
                color = BAMBOO_NODE,
                start = Offset(x = x, y = stalkY - 2.6f),
                end = Offset(x = x + 0.6f, y = stalkY + 2.6f),
                strokeWidth = 1.4f,
                cap = StrokeCap.Round,
            )
        }
    }

    private fun DrawScope.drawEar(center: Offset, tilt: Float) {
        withTransform({
            translate(left = center.x, top = center.y)
            rotate(degrees = tilt, pivot = Offset.Zero)
        }) {
            drawPath(path = oval(x = -11f, y = -13f, width = 22f, height = 26f), color = MASK)
            drawPath(path = oval(x = -6.5f, y = -6f, width = 13f, height = 17f), color = LEGS)
        }
    }

    /**
     * Draws the white cheeks, muzzle and eyebrows, with a russet tear stripe below each eye.
     */
    private fun DrawScope.drawMask(head: Path) {
        clipPath(path = head) {
            drawPath(path = oval(x = -30f, y = -3f, width = 20f, height = 20f), color = MASK)
            drawPath(path = oval(x = 12f, y = -3f, width = 20f, height = 20f), color = MASK)
            drawPath(path = oval(x = -13f, y = 0f, width = 28f, height = 23f), color = MASK)
            drawPath(path = oval(x = -15f, y = -16f, width = 11f, height = 7f), color = MASK)
            drawPath(path = oval(x = 6f, y = -16f, width = 11f, height = 7f), color = MASK)

            val stripes = Path().apply {
                moveTo(x = -10f, y = 1f)
                quadraticTo(x1 = -14f, y1 = 8f, x2 = -12f, y2 = 16f)
                moveTo(x = 12f, y = 1f)
                quadraticTo(x1 = 16f, y1 = 8f, x2 = 14f, y2 = 16f)
            }
            drawPath(path = stripes, color = fur, style = Stroke(width = 4.5f, cap = StrokeCap.Round))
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
        val LEGS = Color(red = 0.16f, green = 0.10f, blue = 0.09f)
        val MASK = Color(red = 0.98f, green = 0.95f, blue = 0.89f)
        val BAMBOO = Color(red = 0.55f, green = 0.73f, blue = 0.30f)
        val BAMBOO_NODE = Color(red = 0.36f, green = 0.52f, blue = 0.20f)
        val LEAF = Color(red = 0.42f, green = 0.68f, blue = 0.27f)
        val LEAF_DARK = Color(red = 0.30f, green = 0.55f, blue = 0.22f)
    }
}
