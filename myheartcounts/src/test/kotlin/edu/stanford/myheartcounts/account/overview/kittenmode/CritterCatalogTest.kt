//
// This source file is part of the My Heart Counts Android open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package edu.stanford.myheartcounts.account.overview.kittenmode

import com.google.common.truth.Truth.assertThat
import edu.stanford.myheartcounts.account.overview.kittenmode.ui.Critter
import org.junit.Test
import kotlin.random.Random
import kotlin.time.Duration.Companion.seconds

class CritterCatalogTest {
    private val catalog = CritterCatalogImpl(random = Random(seed = 1))

    @Test
    fun `rolls runs within the critters' ranges`() {
        // when
        val critters = List(size = 200) { catalog.randomCritter() }

        // then
        assertThat(critters.map { it.scale }.all { it in 0.7f..1.3f }).isTrue()
        assertThat(critters.map { it.track }.all { it in 0.15f..0.85f }).isTrue()
        assertThat(critters.map { it.duration }.all { it in 3.seconds..5.seconds }).isTrue()
        val (tiny, grown) = critters.partition { (it.look as? Critter.Look.Kitten)?.kitten?.isTiny == true }
        assertThat(grown.map { it.cadence }.all { it in 3f..4.5f }).isTrue()
        assertThat(tiny.map { it.cadence }.all { it in 3.9f..5.85f }).isTrue()
        assertThat(critters.map { it.runsRight }.toSet()).containsExactly(true, false)
    }

    @Test
    fun `rolls every kind of critter`() {
        // when
        val looks = List(size = 200) { catalog.randomCritter().look::class }.toSet()

        // then
        assertThat(looks).containsExactly(
            Critter.Look.Kitten::class,
            Critter.Look.RedPanda::class,
            Critter.Look.Penguin::class,
            Critter.Look.PenguinFamily::class,
        )
    }

    @Test
    fun `gives each critter its own run`() {
        // when
        val ids = List(size = 20) { catalog.randomCritter().id }

        // then
        assertThat(ids.toSet()).hasSize(20)
    }
}
