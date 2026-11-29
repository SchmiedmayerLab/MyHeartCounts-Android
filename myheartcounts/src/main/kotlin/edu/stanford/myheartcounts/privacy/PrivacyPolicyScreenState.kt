//
// This source file is part of the My Heart Counts Android open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package edu.stanford.myheartcounts.privacy

import org.grovealliance.ui.ComposableContent
import org.grovealliance.ui.GroveErrorLayout
import org.grovealliance.ui.LoadingLayout

/**
 * The loading, failed or ready state of the privacy policy screen.
 */
sealed interface PrivacyPolicyScreenState {

    /**
     * The content shown for this state.
     */
    val layout: ComposableContent

    /**
     * The privacy policy is being read.
     */
    data object Loading : PrivacyPolicyScreenState {
        override val layout = LoadingLayout()
    }

    /**
     * The privacy policy couldn't be loaded or there is none; [layout] offers to try again.
     */
    data class Error(override val layout: GroveErrorLayout) : PrivacyPolicyScreenState

    /**
     * The privacy policy, shown by [layout].
     */
    data class Content(override val layout: ComposableContent) : PrivacyPolicyScreenState
}
