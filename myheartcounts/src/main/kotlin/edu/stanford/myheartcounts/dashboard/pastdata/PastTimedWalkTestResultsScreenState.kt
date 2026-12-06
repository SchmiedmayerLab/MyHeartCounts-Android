//
// This source file is part of the My Heart Counts Android open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package edu.stanford.myheartcounts.dashboard.pastdata

import edu.stanford.myheartcounts.dashboard.pastdata.ui.PastTimedWalkTestResultsLayout
import org.grovealliance.ui.ComposableContent
import org.grovealliance.ui.GroveErrorLayout
import org.grovealliance.ui.LoadingLayout

/**
 * The loading, failed or ready state of the past timed test results screen.
 */
sealed interface PastTimedWalkTestResultsScreenState {

    /**
     * The content shown for this state.
     */
    val layout: ComposableContent

    /**
     * The results are being read.
     */
    data object Loading : PastTimedWalkTestResultsScreenState {
        override val layout = LoadingLayout()
    }

    /**
     * The results couldn't be read; [layout] offers to try again.
     */
    data class Error(override val layout: GroveErrorLayout) : PastTimedWalkTestResultsScreenState

    /**
     * The results were read and are listed by [layout].
     */
    data class Content(override val layout: PastTimedWalkTestResultsLayout) : PastTimedWalkTestResultsScreenState
}
