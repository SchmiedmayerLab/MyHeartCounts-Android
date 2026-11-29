//
// This source file is part of the My Heart Counts Android open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package edu.stanford.myheartcounts.privacy.ui

import androidx.compose.runtime.Composable
import edu.stanford.myheartcounts.privacy.PrivacyPolicyViewModel
import org.grovealliance.core.viewmodel.groveViewModel

/**
 * The privacy policy of the participant's study variant.
 */
@Composable
fun PrivacyPolicyScreen() {
    val viewModel = groveViewModel<PrivacyPolicyViewModel>()
    viewModel.screen.Content()
}
