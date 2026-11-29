//
// This source file is part of the My Heart Counts Android open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package edu.stanford.myheartcounts.dashboard.score

import org.grovealliance.ui.ComposableContent
import org.grovealliance.ui.GroveErrorLayout
import org.grovealliance.ui.GroveSectionList
import org.grovealliance.ui.LoadingLayout

/**
 * The loading, failed, or ready state of the explanation of the overall heart health score.
 */
sealed interface HeartHealthScoreLayoutState {

    /**
     * The content to render for this state.
     */
    val layout: ComposableContent

    /**
     * The participant's scores are not yet known.
     */
    data object Loading : HeartHealthScoreLayoutState {
        override val layout = LoadingLayout()
    }

    /**
     * Loading failed; [layout] offers a retry.
     */
    data class Error(override val layout: GroveErrorLayout) : HeartHealthScoreLayoutState

    /**
     * The scores are known and rendered by [layout].
     */
    data class Content(override val layout: GroveSectionList) : HeartHealthScoreLayoutState
}
