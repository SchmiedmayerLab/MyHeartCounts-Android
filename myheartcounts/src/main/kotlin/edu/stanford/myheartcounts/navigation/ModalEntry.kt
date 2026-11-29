//
// This source file is part of the My Heart Counts Android open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
// SPDX-License-Identifier: MIT
//

package edu.stanford.myheartcounts.navigation

import androidx.compose.runtime.Composable
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.ui.NavDisplay
import org.grovealliance.ui.verticalModalEnter
import org.grovealliance.ui.verticalModalExit

/**
 * Adds an entry for [K] presented as a full-screen modal: it slides up from the bottom over the
 * existing navigation content, and back down when dismissed, including by a predictive back
 * gesture.
 */
internal inline fun <reified K : NavKey> EntryProviderScope<NavKey>.modal(
    noinline content: @Composable (K) -> Unit,
) {
    entry<K>(
        metadata = NavDisplay.transitionSpec { verticalModalEnter } +
            NavDisplay.popTransitionSpec { verticalModalExit } +
            NavDisplay.predictivePopTransitionSpec { verticalModalExit },
        content = content,
    )
}
