//
// This source file is part of the My Heart Counts Android open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package edu.stanford.myheartcounts.account.overview.kittenmode

import edu.stanford.myheartcounts.account.overview.kittenmode.ui.Critter
import edu.stanford.myheartcounts.account.overview.kittenmode.ui.DrawnPenguin
import java.util.UUID
import kotlin.time.Duration

object CritterFixtures {
    fun create(
        id: UUID = UUID(0L, 0L),
        look: Critter.Look = Critter.Look.Penguin(penguin = DrawnPenguin(kind = DrawnPenguin.Kind.Classic)),
        scale: Float = 0f,
        track: Float = 0f,
        runsRight: Boolean = false,
        duration: Duration = Duration.ZERO,
        cadence: Float = 0f,
    ) = Critter(
        id = id,
        look = look,
        scale = scale,
        track = track,
        runsRight = runsRight,
        duration = duration,
        cadence = cadence,
    )
}
