//
// This source file is part of the My Heart Counts Android open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package edu.stanford.myheartcounts.account.overview.kittenmode

import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Test
import java.util.UUID
import kotlin.time.Duration.Companion.seconds

@OptIn(ExperimentalCoroutinesApi::class)
class KittenModeTest {
    private val catalog = FakeCritterCatalog()
    private val first = CritterFixtures.create(
        id = UUID(0L, 1L),
        duration = 3.seconds,
    )
    private val second = CritterFixtures.create(
        id = UUID(0L, 2L),
        duration = 5.seconds,
    )

    @Test
    fun `released critters run side by side in the order they were released`() = runTest {
        // given
        catalog.setCritters(critters = listOf(first, second))
        val kittenMode = KittenModeImpl(
            catalog = catalog,
            scope = backgroundScope,
        )

        // when
        kittenMode.releaseCritter()
        kittenMode.releaseCritter()

        // then
        assertThat(kittenMode.currentCritters).containsExactly(first, second).inOrder()
    }

    @Test
    fun `a critter is gone once its run is over`() = runTest {
        // given
        catalog.setCritters(critters = listOf(first, second))
        val kittenMode = KittenModeImpl(
            catalog = catalog,
            scope = backgroundScope,
        )
        kittenMode.releaseCritter()
        kittenMode.releaseCritter()

        // when
        advanceTimeBy(delayTime = 3.seconds)
        runCurrent()

        // then
        assertThat(kittenMode.currentCritters).containsExactly(second)
    }
}
