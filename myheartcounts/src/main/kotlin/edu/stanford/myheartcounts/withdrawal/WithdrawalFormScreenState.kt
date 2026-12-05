//
// This source file is part of the My Heart Counts Android open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package edu.stanford.myheartcounts.withdrawal

import edu.stanford.myheartcounts.withdrawal.ui.WithdrawalFormLayout
import org.grovealliance.ui.ComposableContent
import org.grovealliance.ui.GroveErrorLayout
import org.grovealliance.ui.LoadingLayout

/**
 * The loading, failed or ready state of the withdrawal form screen.
 */
sealed interface WithdrawalFormScreenState {

    /**
     * The content shown for this state.
     */
    val layout: ComposableContent

    /**
     * The withdrawal form is being read.
     */
    data object Loading : WithdrawalFormScreenState {
        override val layout = LoadingLayout()
    }

    /**
     * The withdrawal form couldn't be loaded; [layout] offers to try again.
     */
    data class Error(override val layout: GroveErrorLayout) : WithdrawalFormScreenState

    /**
     * The withdrawal form, ready to be signed.
     */
    data class Content(override val layout: WithdrawalFormLayout) : WithdrawalFormScreenState
}
