//
// This source file is part of the My Heart Counts Android open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package edu.stanford.myheartcounts.onboarding

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import edu.stanford.myheartcounts.ui.WebPageLayout
import org.grovealliance.ui.BottomSheetComposableContent
import org.grovealliance.ui.GroveAppBar
import org.grovealliance.ui.StaticGroveScaffold

/**
 * A bottom sheet showing [page] beneath the given [appBar].
 */
data class WebViewSheet(
    val appBar: GroveAppBar,
    val page: WebPageLayout,
) : BottomSheetComposableContent {

    @Composable
    override fun Content(modifier: Modifier) {
        StaticGroveScaffold(appBar = appBar) {
            page.Content()
        }
    }
}
