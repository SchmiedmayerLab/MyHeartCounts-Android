//
// This source file is part of the My Heart Counts Android open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package edu.stanford.myheartcounts.withdrawal.ui

import androidx.compose.runtime.Composable
import edu.stanford.myheartcounts.withdrawal.WithdrawalFormViewModel
import org.grovealliance.core.viewmodel.groveViewModel

/**
 * The form in which the participant signs their withdrawal from the study.
 */
@Composable
fun WithdrawalFormScreen() {
    val viewModel = groveViewModel<WithdrawalFormViewModel>()
    viewModel.screen.Content()
}
