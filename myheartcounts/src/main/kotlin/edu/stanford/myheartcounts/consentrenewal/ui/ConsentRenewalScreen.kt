//
// This source file is part of the My Heart Counts Android open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package edu.stanford.myheartcounts.consentrenewal.ui

import androidx.compose.runtime.Composable
import edu.stanford.myheartcounts.consentrenewal.ConsentRenewalViewModel
import org.grovealliance.core.viewmodel.groveViewModel

/**
 * The flow in which the participant signs version [version] of the consent document again.
 */
@Composable
fun ConsentRenewalScreen(version: String) {
    val viewModel = groveViewModel<ConsentRenewalViewModel> {
        putString(ConsentRenewalViewModel.KEY_VERSION, version)
    }
    viewModel.screen.Content()
}
