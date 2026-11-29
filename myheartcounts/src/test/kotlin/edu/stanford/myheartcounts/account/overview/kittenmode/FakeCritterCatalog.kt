//
// This source file is part of the My Heart Counts Android open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package edu.stanford.myheartcounts.account.overview.kittenmode

import edu.stanford.myheartcounts.account.overview.kittenmode.ui.Critter

/**
 * A [CritterCatalog] handing out the critters set with [setCritters], in order.
 */
class FakeCritterCatalog : CritterCatalog {
    private var critters = ArrayDeque<Critter>()

    /**
     * Sets the critters handed out by [randomCritter].
     */
    fun setCritters(critters: List<Critter>) {
        this.critters = ArrayDeque(critters)
    }

    override fun randomCritter(): Critter = critters.removeFirst()
}
