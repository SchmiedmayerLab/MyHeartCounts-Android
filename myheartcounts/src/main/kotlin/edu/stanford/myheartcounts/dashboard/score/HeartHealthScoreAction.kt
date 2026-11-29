//
// This source file is part of the My Heart Counts Android open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package edu.stanford.myheartcounts.dashboard.score

import edu.stanford.myheartcounts.dashboard.HeartScoreComponent

/**
 * An intent raised by the explanation of the overall heart health score.
 */
sealed interface HeartHealthScoreAction {

    /**
     * The participant opened the details of [component].
     */
    data class ComponentSelected(val component: HeartScoreComponent) : HeartHealthScoreAction

    /**
     * The participant chose to add data for [component].
     */
    data class AddDataSelected(val component: HeartScoreComponent) : HeartHealthScoreAction

    /**
     * The participant closed the explanation.
     */
    data object Close : HeartHealthScoreAction
}
