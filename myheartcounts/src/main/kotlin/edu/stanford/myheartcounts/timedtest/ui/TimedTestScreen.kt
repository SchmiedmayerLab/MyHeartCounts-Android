//
// This source file is part of the My Heart Counts Android open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package edu.stanford.myheartcounts.timedtest.ui

import androidx.compose.runtime.Composable
import edu.stanford.myheartcounts.timedtest.TimedTestViewModel
import org.grovealliance.core.viewmodel.groveViewModel

/**
 * Takes the timed test of the encoded [request].
 */
@Composable
fun TimedTestScreen(request: String) {
    val viewModel = groveViewModel<TimedTestViewModel> {
        putString(TimedTestViewModel.KEY_REQUEST, request)
    }
    viewModel.screen.Content()
}
