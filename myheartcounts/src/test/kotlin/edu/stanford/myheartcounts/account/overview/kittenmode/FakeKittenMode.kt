//
// This source file is part of the My Heart Counts Android open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package edu.stanford.myheartcounts.account.overview.kittenmode

import edu.stanford.myheartcounts.account.overview.kittenmode.ui.Critter
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * A [KittenMode] that counts its releases and runs no critters.
 */
class FakeKittenMode : KittenMode {
    private val running = MutableStateFlow(emptyList<Critter>())
    private var _releases = 0

    /**
     * How often [releaseCritter] was called.
     */
    val releases: Int get() = _releases

    override val critters: StateFlow<List<Critter>> = running.asStateFlow()

    override val currentCritters: List<Critter> get() = running.value

    override fun releaseCritter() {
        _releases += 1
    }
}
