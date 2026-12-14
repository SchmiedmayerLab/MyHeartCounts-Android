//
// This source file is part of the My Heart Counts Android open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package edu.stanford.myheartcounts.consentrenewal

import org.grovealliance.ui.ComposableContent
import org.grovealliance.ui.LoadingLayout

/**
 * The loading or ready state of the consent renewal flow.
 */
sealed interface ConsentRenewalScreenState {

    /**
     * The content shown for this state.
     */
    val layout: ComposableContent

    /**
     * The flow's documents are being read.
     */
    data object Loading : ConsentRenewalScreenState {
        override val layout = LoadingLayout()
    }

    /**
     * The page of [step], shown as [layout].
     */
    data class Content(
        val step: ConsentRenewalStep,
        override val layout: ComposableContent,
    ) : ConsentRenewalScreenState
}
