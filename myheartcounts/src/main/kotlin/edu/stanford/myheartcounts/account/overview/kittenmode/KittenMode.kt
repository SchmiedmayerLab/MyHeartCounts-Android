//
// This source file is part of the My Heart Counts Android open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package edu.stanford.myheartcounts.account.overview.kittenmode

import edu.stanford.myheartcounts.account.overview.kittenmode.ui.Critter
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * The secret kitten mode: each [releaseCritter] sends a random kitten, red panda or penguin across
 * the screen.
 */
interface KittenMode {

    /**
     * The critters currently running, in the order they were released.
     */
    val critters: StateFlow<List<Critter>>

    /**
     * The critters currently running; see [critters].
     */
    val currentCritters: List<Critter>

    /**
     * Releases a random critter, which runs for its [Critter.duration] and is then gone.
     */
    fun releaseCritter()
}

/**
 * Default [KittenMode] implementation, rolling critters from [catalog] and timing their runs on
 * [scope].
 */
class KittenModeImpl(
    private val catalog: CritterCatalog,
    private val scope: CoroutineScope,
) : KittenMode {
    private val running = MutableStateFlow(emptyList<Critter>())

    override val critters = running.asStateFlow()

    override val currentCritters get() = running.value

    override fun releaseCritter() {
        val critter = catalog.randomCritter()
        running.update { it + critter }
        scope.launch {
            delay(duration = critter.duration)
            running.update { critters -> critters.filterNot { it.id == critter.id } }
        }
    }
}
