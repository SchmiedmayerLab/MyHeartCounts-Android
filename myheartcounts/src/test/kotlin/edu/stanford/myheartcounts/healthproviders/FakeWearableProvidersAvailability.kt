//
// This source file is part of the My Heart Counts Android open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package edu.stanford.myheartcounts.healthproviders

import kotlinx.coroutines.flow.MutableStateFlow

class FakeWearableProvidersAvailability(isEnabled: Boolean = false) : WearableProvidersAvailability {

    override val isEnabled = MutableStateFlow(isEnabled)
}
