//
// This source file is part of the My Heart Counts Android open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package edu.stanford.myheartcounts.account.overview.kittenmode.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import org.grovealliance.testing.screenshot.ScreenshotTest
import org.junit.Test
import java.util.UUID
import kotlin.time.Duration.Companion.seconds

class CritterScreenshotTest : ScreenshotTest() {
    private val base = Critter(
        id = UUID(0L, 0L),
        look = Critter.Look.Kitten(
            kitten = DrawnKitten(
                coat = DrawnKitten.Coat(
                    fur = Color(red = 0.96f, green = 0.65f, blue = 0.30f),
                    points = null,
                    stripes = Color(red = 0.84f, green = 0.45f, blue = 0.14f),
                    patches = null,
                    hasBib = false,
                    hasGloves = false,
                ),
                eyes = DrawnKitten.Eyes(
                    left = Color(red = 0.20f, green = 0.78f, blue = 0.35f),
                    right = Color(red = 0.20f, green = 0.78f, blue = 0.35f),
                ),
                isTiny = false,
            ),
        ),
        scale = 1f,
        track = 0.08f,
        runsRight = true,
        duration = 4.seconds,
        cadence = 0.25f,
    )
    private val kitten = base.look as Critter.Look.Kitten
    private val calico = base.copy(
        look = kitten.copy(
            kitten = kitten.kitten.copy(
                coat = kitten.kitten.coat.copy(
                    fur = Color(red = 0.98f, green = 0.97f, blue = 0.95f),
                    stripes = null,
                    patches = DrawnKitten.Patches(
                        large = Color(red = 0.93f, green = 0.56f, blue = 0.20f),
                        small = Color(red = 0.20f, green = 0.18f, blue = 0.18f),
                    ),
                ),
            ),
        ),
        track = 0.2f,
        runsRight = false,
    )
    private val tuxedo = base.copy(
        look = kitten.copy(
            kitten = kitten.kitten.copy(
                coat = kitten.kitten.coat.copy(
                    fur = Color(red = 0.17f, green = 0.17f, blue = 0.19f),
                    stripes = null,
                    hasBib = true,
                ),
            ),
        ),
        track = 0.32f,
    )
    private val siamese = base.copy(
        look = kitten.copy(
            kitten = kitten.kitten.copy(
                coat = kitten.kitten.coat.copy(
                    fur = Color(red = 0.95f, green = 0.89f, blue = 0.78f),
                    points = Color(red = 0.34f, green = 0.25f, blue = 0.21f),
                    stripes = null,
                ),
                eyes = DrawnKitten.Eyes(
                    left = Color(red = 0f, green = 0.48f, blue = 1f),
                    right = Color(red = 0f, green = 0.48f, blue = 1f),
                ),
            ),
        ),
        track = 0.44f,
        runsRight = false,
    )
    private val redPanda = base.copy(
        look = Critter.Look.RedPanda(
            redPanda = DrawnRedPanda(
                fur = Color(red = 0.76f, green = 0.31f, blue = 0.13f),
                hasBamboo = false,
                hasCurledTail = false,
            ),
        ),
        track = 0.56f,
    )
    private val penguin = base.copy(
        look = Critter.Look.Penguin(penguin = DrawnPenguin(kind = DrawnPenguin.Kind.Classic)),
        track = 0.68f,
        runsRight = false,
    )
    private val chick = base.copy(
        look = Critter.Look.Penguin(penguin = DrawnPenguin(kind = DrawnPenguin.Kind.Chick)),
        track = 0.8f,
    )

    private val oddEyed = base.copy(
        look = kitten.copy(
            kitten = kitten.kitten.copy(
                coat = kitten.kitten.coat.copy(
                    fur = Color(red = 0.98f, green = 0.97f, blue = 0.95f),
                    stripes = null,
                ),
                eyes = DrawnKitten.Eyes(
                    left = Color(red = 0f, green = 0.48f, blue = 1f),
                    right = Color(red = 1f, green = 0.58f, blue = 0f),
                ),
            ),
        ),
    )
    private val birman = base.copy(
        look = kitten.copy(
            kitten = kitten.kitten.copy(
                coat = kitten.kitten.coat.copy(
                    fur = Color(red = 0.97f, green = 0.92f, blue = 0.83f),
                    points = Color(red = 0.45f, green = 0.33f, blue = 0.26f),
                    stripes = null,
                    hasGloves = true,
                ),
                eyes = DrawnKitten.Eyes(
                    left = Color(red = 0f, green = 0.48f, blue = 1f),
                    right = Color(red = 0f, green = 0.48f, blue = 1f),
                ),
            ),
        ),
        runsRight = false,
    )
    private val cream = base.copy(
        look = kitten.copy(
            kitten = kitten.kitten.copy(
                coat = kitten.kitten.coat.copy(
                    fur = Color(red = 0.99f, green = 0.88f, blue = 0.70f),
                    stripes = null,
                ),
            ),
        ),
    )
    private val bambooRedPanda = redPanda.copy(
        look = Critter.Look.RedPanda(
            redPanda = DrawnRedPanda(
                fur = Color(red = 0.76f, green = 0.31f, blue = 0.13f),
                hasBamboo = true,
                hasCurledTail = false,
            ),
        ),
        runsRight = false,
    )
    private val emperor = base.copy(
        look = Critter.Look.Penguin(penguin = DrawnPenguin(kind = DrawnPenguin.Kind.Emperor)),
    )
    private val gentoo = base.copy(
        look = Critter.Look.Penguin(penguin = DrawnPenguin(kind = DrawnPenguin.Kind.Gentoo)),
        runsRight = false,
    )

    private val tinyKitten = base.copy(
        look = kitten.copy(kitten = kitten.kitten.copy(isTiny = true)),
    )
    private val curledTail = redPanda.copy(
        look = Critter.Look.RedPanda(
            redPanda = DrawnRedPanda(
                fur = Color(red = 0.90f, green = 0.50f, blue = 0.24f),
                hasBamboo = false,
                hasCurledTail = true,
            ),
        ),
        runsRight = false,
    )
    private val family = base.copy(
        look = Critter.Look.PenguinFamily(
            parent = DrawnPenguin(kind = DrawnPenguin.Kind.Emperor),
            chicks = 2,
        ),
    )

    private val greyTabby = base.copy(
        look = kitten.copy(
            kitten = kitten.kitten.copy(
                coat = kitten.kitten.coat.copy(
                    fur = Color(red = 0.66f, green = 0.67f, blue = 0.69f),
                    stripes = Color(red = 0.38f, green = 0.39f, blue = 0.42f),
                ),
            ),
        ),
        runsRight = false,
    )
    private val gingerAndWhite = base.copy(
        look = kitten.copy(
            kitten = kitten.kitten.copy(
                coat = kitten.kitten.coat.copy(
                    fur = Color(red = 0.96f, green = 0.62f, blue = 0.28f),
                    stripes = null,
                    hasBib = true,
                ),
            ),
        ),
    )
    private val tortoiseshell = base.copy(
        look = kitten.copy(
            kitten = kitten.kitten.copy(
                coat = kitten.kitten.coat.copy(
                    fur = Color(red = 0.24f, green = 0.17f, blue = 0.14f),
                    stripes = null,
                    patches = DrawnKitten.Patches(
                        large = Color(red = 0.86f, green = 0.50f, blue = 0.18f),
                        small = Color(red = 0.96f, green = 0.84f, blue = 0.62f),
                    ),
                ),
            ),
        ),
        runsRight = false,
    )
    private val rockhopper = base.copy(
        look = Critter.Look.Penguin(penguin = DrawnPenguin(kind = DrawnPenguin.Kind.Rockhopper)),
    )

    @Test
    fun `Critter screenshot`() {
        // given
        val critters = column(
            critters = listOf(base, calico, tuxedo, siamese, redPanda, penguin, chick),
            isLeft = true,
        ) + column(
            critters = listOf(oddEyed, birman, cream, bambooRedPanda, emperor, gentoo),
            isLeft = false,
        )

        // when / then
        screenshot {
            Canvas(modifier = Modifier.fillMaxSize()) {
                for ((critter, elapsed) in critters) {
                    critter.draw(
                        scope = this,
                        elapsed = elapsed,
                    )
                }
            }
        }
    }

    @Test
    fun `Critter variants screenshot`() {
        // given
        val variants = listOf(tinyKitten, curledTail, family, greyTabby, gingerAndWhite, tortoiseshell, rockhopper)
        val critters = variants.mapIndexed { index, critter ->
            critter.copy(track = 0.08f + index * 0.13f) to critter.duration / 2
        }

        // when / then
        screenshot {
            Canvas(modifier = Modifier.fillMaxSize()) {
                for ((critter, elapsed) in critters) {
                    critter.draw(
                        scope = this,
                        elapsed = elapsed,
                    )
                }
            }
        }
    }

    /**
     * Places [critters] one below the other in the left or right half of the screen, each paused
     * where its run passes that half.
     */
    private fun column(critters: List<Critter>, isLeft: Boolean) = critters.mapIndexed { index, critter ->
        val isAhead = critter.runsRight != isLeft
        critter.copy(track = 0.08f + index * 0.13f) to critter.duration * (if (isAhead) 0.7 else 0.3)
    }
}
