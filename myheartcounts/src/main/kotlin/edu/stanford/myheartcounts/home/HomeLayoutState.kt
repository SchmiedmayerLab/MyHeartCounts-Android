//
// This source file is part of the My Heart Counts Android open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package edu.stanford.myheartcounts.home

import edu.stanford.myheartcounts.home.ui.HomeContentLayout
import org.grovealliance.ui.ComposableContent
import org.grovealliance.ui.GroveErrorLayout
import org.grovealliance.ui.LoadingLayout

/**
 * The loading, failed, or ready state of the Home tab.
 */
sealed interface HomeLayoutState {
    /**
     * The content to render for this state.
     */
    val layout: ComposableContent

    /**
     * The study bundle is being loaded and the participant's tasks are not yet known.
     */
    data object Loading : HomeLayoutState {
        override val layout = LoadingLayout()
    }

    /**
     * Loading failed; [layout] offers a retry.
     */
    data class Error(override val layout: GroveErrorLayout) : HomeLayoutState

    /**
     * Tasks are available and rendered by [layout].
     */
    data class Content(override val layout: HomeContentLayout) : HomeLayoutState
}
