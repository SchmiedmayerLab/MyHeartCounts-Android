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
 * Provides the [AppOverrides] in effect.
 */
interface AppOverridesProvider {

    /**
     * The overrides in effect, updated as they change.
     */
    val overrides: StateFlow<AppOverrides>

    /**
     * The overrides in effect.
     */
    val currentOverrides: AppOverrides
}

/**
 * [AppOverridesProvider] that overrides nothing, ever.
 */
class DefaultAppOverridesProvider : AppOverridesProvider {

    override val overrides: StateFlow<AppOverrides> = MutableStateFlow(AppOverrides.NONE).asStateFlow()

    override val currentOverrides: AppOverrides get() = overrides.value
}

/**
 * [AppOverridesProvider] whose overrides can be changed while the app runs. They start out
 * overriding nothing and are not persisted.
 */
class ConfigurableAppOverridesProvider : AppOverridesProvider {

    private val current = MutableStateFlow(AppOverrides.NONE)

    override val overrides: StateFlow<AppOverrides> = current.asStateFlow()

    override val currentOverrides: AppOverrides get() = current.value

    /**
     * Puts [overrides] into effect.
     */
    fun set(overrides: AppOverrides) {
        current.value = overrides
    }
}
