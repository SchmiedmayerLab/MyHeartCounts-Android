//
// This source file is part of the My Heart Counts Android open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package edu.stanford.myheartcounts.dashboard.score

import org.grovealliance.ui.GroveSectionList
import org.grovealliance.ui.groveSectionList

/**
 * A [HeartHealthScoreMapper] recording every input it maps, to an empty layout.
 */
class FakeHeartHealthScoreMapper : HeartHealthScoreMapper {
    private val receivedInputs = mutableListOf<HeartHealthScoreInput>()

    /**
     * Every input mapped so far, in order.
     */
    val inputs: List<HeartHealthScoreInput> get() = receivedInputs.toList()

    override fun map(input: HeartHealthScoreInput): GroveSectionList {
        receivedInputs += input
        return groveSectionList {}
    }
}
