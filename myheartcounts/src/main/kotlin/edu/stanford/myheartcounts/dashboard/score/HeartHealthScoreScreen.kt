//
// This source file is part of the My Heart Counts Android open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package edu.stanford.myheartcounts.dashboard.score

import androidx.compose.runtime.Composable
import org.grovealliance.core.viewmodel.groveViewModel

/**
 * Explains how the participant's overall heart health score is calculated, and how to complete it.
 */
@Composable
fun HeartHealthScoreScreen() {
    val viewModel = groveViewModel<HeartHealthScoreViewModel>()
    viewModel.screen.Content()
}
