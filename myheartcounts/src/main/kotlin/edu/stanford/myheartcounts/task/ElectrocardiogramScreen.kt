//
// This source file is part of the My Heart Counts Android open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package edu.stanford.myheartcounts.task

import androidx.compose.runtime.Composable
import kotlinx.serialization.json.Json
import org.grovealliance.core.viewmodel.groveViewModel

/**
 * The electrocardiogram [request] asks for: its instructions and, once marked as complete, a
 * confirmation.
 */
@Composable
fun ElectrocardiogramScreen(request: ElectrocardiogramRequest) {
    val viewModel = groveViewModel<ElectrocardiogramViewModel> {
        putString(ElectrocardiogramViewModel.KEY_REQUEST, Json.encodeToString(ElectrocardiogramRequest.serializer(), request))
    }
    viewModel.screen.Content()
}
