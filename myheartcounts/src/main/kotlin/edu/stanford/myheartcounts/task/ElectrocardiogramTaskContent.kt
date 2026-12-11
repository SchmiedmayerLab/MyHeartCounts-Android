//
// This source file is part of the My Heart Counts Android open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package edu.stanford.myheartcounts.task

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import kotlinx.coroutines.flow.StateFlow
import org.grovealliance.ui.ComposableContent
import org.grovealliance.ui.GroveScaffold
import org.grovealliance.ui.GroveScaffoldState

/**
 * The full-screen electrocardiogram task: the current [page] below the app bar of [scaffoldState].
 */
data class ElectrocardiogramTaskContent(
    val scaffoldState: GroveScaffoldState,
    val page: StateFlow<ComposableContent>,
) : ComposableContent {

    @Composable
    override fun Content(modifier: Modifier) {
        val currentPage by page.collectAsState()
        GroveScaffold(state = scaffoldState) {
            currentPage.Content(modifier = modifier)
        }
    }
}
