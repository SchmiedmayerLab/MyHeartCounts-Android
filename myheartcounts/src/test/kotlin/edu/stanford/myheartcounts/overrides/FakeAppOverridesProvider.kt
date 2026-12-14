//
// This source file is part of the My Heart Counts Android open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package edu.stanford.myheartcounts.overrides

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * [AppOverridesProvider] holding the overrides in memory, overriding nothing until [setOverrides].
 */
class FakeAppOverridesProvider : AppOverridesProvider {
    private val current = MutableStateFlow(AppOverrides.NONE)

    override val overrides: StateFlow<AppOverrides> = current.asStateFlow()

    override val currentOverrides: AppOverrides get() = current.value

    fun setOverrides(overrides: AppOverrides) {
        current.value = overrides
    }
}
