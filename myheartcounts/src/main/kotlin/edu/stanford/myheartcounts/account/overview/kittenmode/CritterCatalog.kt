//
// This source file is part of the My Heart Counts Android open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

@file:Suppress("detekt:MagicNumber")

package edu.stanford.myheartcounts.account.overview.kittenmode

import androidx.compose.ui.graphics.Color
import edu.stanford.myheartcounts.account.overview.kittenmode.ui.Critter
import edu.stanford.myheartcounts.account.overview.kittenmode.ui.DrawnKitten
import edu.stanford.myheartcounts.account.overview.kittenmode.ui.DrawnPenguin
import edu.stanford.myheartcounts.account.overview.kittenmode.ui.DrawnRedPanda
import java.util.UUID
import kotlin.random.Random
import kotlin.time.Duration.Companion.seconds

/**
 * Every critter that can run across the screen.
 */
interface CritterCatalog {

    /**
     * A random critter with a random run: half of the critters are kittens, a quarter red pandas and
     * a quarter penguins.
     */
    fun randomCritter(): Critter
}

/**
 * Default [CritterCatalog] implementation, rolling with [random].
 */
class CritterCatalogImpl(
    private val random: Random,
) : CritterCatalog {

    private val kittenCoats = listOf(
        coat(fur = Color(red = 0.96f, green = 0.65f, blue = 0.30f), stripes = Color(red = 0.84f, green = 0.45f, blue = 0.14f)),
        coat(fur = Color(red = 0.64f, green = 0.54f, blue = 0.44f), stripes = Color(red = 0.32f, green = 0.25f, blue = 0.20f)),
        coat(fur = Color(red = 0.60f, green = 0.63f, blue = 0.68f)),
        coat(fur = Color(red = 0.17f, green = 0.17f, blue = 0.19f)),
        coat(fur = Color(red = 0.98f, green = 0.97f, blue = 0.95f)),
        coat(fur = Color(red = 0.17f, green = 0.17f, blue = 0.19f), hasBib = true),
        coat(
            fur = Color(red = 0.98f, green = 0.97f, blue = 0.95f),
            patches = DrawnKitten.Patches(
                large = Color(red = 0.93f, green = 0.56f, blue = 0.20f),
                small = Color(red = 0.20f, green = 0.18f, blue = 0.18f),
            ),
        ),
        coat(fur = Color(red = 0.95f, green = 0.89f, blue = 0.78f), points = Color(red = 0.34f, green = 0.25f, blue = 0.21f)),
        coat(fur = Color(red = 0.99f, green = 0.88f, blue = 0.70f)),
        coat(
            fur = Color(red = 0.97f, green = 0.92f, blue = 0.83f),
            points = Color(red = 0.45f, green = 0.33f, blue = 0.26f),
            hasGloves = true,
        ),
        coat(fur = Color(red = 0.66f, green = 0.67f, blue = 0.69f), stripes = Color(red = 0.38f, green = 0.39f, blue = 0.42f)),
        coat(fur = Color(red = 0.96f, green = 0.62f, blue = 0.28f), hasBib = true),
        coat(
            fur = Color(red = 0.24f, green = 0.17f, blue = 0.14f),
            patches = DrawnKitten.Patches(
                large = Color(red = 0.86f, green = 0.50f, blue = 0.18f),
                small = Color(red = 0.96f, green = 0.84f, blue = 0.62f),
            ),
        ),
    )
    private val kittenEyes = listOf(
        eyes(color = Color(red = 0.20f, green = 0.78f, blue = 0.35f)),
        eyes(color = BLUE_EYE),
        eyes(color = Color(red = 1f, green = 0.80f, blue = 0f)),
        eyes(color = AMBER_EYE),
        DrawnKitten.Eyes(
            left = BLUE_EYE,
            right = AMBER_EYE,
        ),
    )
    private val redPandaFurs = listOf(
        Color(red = 0.76f, green = 0.31f, blue = 0.13f),
        Color(red = 0.70f, green = 0.25f, blue = 0.11f),
        Color(red = 0.84f, green = 0.39f, blue = 0.16f),
        Color(red = 0.90f, green = 0.50f, blue = 0.24f),
        Color(red = 0.56f, green = 0.19f, blue = 0.09f),
    )

    override fun randomCritter(): Critter {
        val look = randomLook()
        val isTiny = (look as? Critter.Look.Kitten)?.kitten?.isTiny == true
        return Critter(
            id = UUID.randomUUID(),
            look = look,
            scale = random.nextDouble(from = 0.7, until = 1.3).toFloat(),
            track = random.nextDouble(from = 0.15, until = 0.85).toFloat(),
            runsRight = random.nextBoolean(),
            duration = random.nextDouble(from = 3.0, until = 5.0).seconds,
            cadence = random.nextDouble(from = 3.0, until = 4.5).toFloat() * if (isTiny) TINY_CADENCE else 1f,
        )
    }

    private fun randomLook(): Critter.Look = when (random.nextInt(until = 4)) {
        0 -> Critter.Look.RedPanda(
            redPanda = DrawnRedPanda(
                fur = redPandaFurs.random(random = random),
                hasBamboo = random.nextInt(until = 3) == 0,
                hasCurledTail = random.nextInt(until = 4) == 0,
            ),
        )
        1 -> randomPenguins()
        else -> Critter.Look.Kitten(
            kitten = DrawnKitten(
                coat = kittenCoats.random(random = random),
                eyes = kittenEyes.random(random = random),
                isTiny = random.nextInt(until = 4) == 0,
            ),
        )
    }

    /**
     * A single penguin of any kind, or a quarter of the time a grown-up leading two chicks.
     */
    private fun randomPenguins(): Critter.Look = if (random.nextInt(until = 4) == 0) {
        Critter.Look.PenguinFamily(
            parent = DrawnPenguin(kind = PARENTS.random(random = random)),
            chicks = 2,
        )
    } else {
        Critter.Look.Penguin(penguin = DrawnPenguin(kind = DrawnPenguin.Kind.entries.random(random = random)))
    }

    private fun coat(
        fur: Color,
        points: Color? = null,
        stripes: Color? = null,
        patches: DrawnKitten.Patches? = null,
        hasBib: Boolean = false,
        hasGloves: Boolean = false,
    ) = DrawnKitten.Coat(
        fur = fur,
        points = points,
        stripes = stripes,
        patches = patches,
        hasBib = hasBib,
        hasGloves = hasGloves,
    )

    private fun eyes(color: Color) = DrawnKitten.Eyes(
        left = color,
        right = color,
    )

    private companion object {
        val BLUE_EYE = Color(red = 0f, green = 0.48f, blue = 1f)
        val AMBER_EYE = Color(red = 1f, green = 0.58f, blue = 0f)
        const val TINY_CADENCE = 1.3f
        val PARENTS = listOf(
            DrawnPenguin.Kind.Classic,
            DrawnPenguin.Kind.Emperor,
            DrawnPenguin.Kind.Gentoo,
            DrawnPenguin.Kind.Rockhopper,
        )
    }
}
