//
// This source file is part of the My Heart Counts Android open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package edu.stanford.myheartcounts.di

import edu.stanford.myheartcounts.featureflag.AppEnvironment
import edu.stanford.myheartcounts.overrides.AppOverridesProvider
import edu.stanford.myheartcounts.overrides.ConfigurableAppOverridesProvider
import edu.stanford.myheartcounts.overrides.DefaultAppOverridesProvider
import org.grovealliance.core.ConfigurationBuilder

/**
 * Registers the app's [AppOverridesProvider] for the app's [AppEnvironment]: no overrides in
 * production, changeable ones in testing.
 */
fun ConfigurationBuilder.appOverridesConfigurations() {
    singleton<AppOverridesProvider> {
        when (dependency<AppEnvironment>()) {
            AppEnvironment.Production -> DefaultAppOverridesProvider()
            AppEnvironment.Testing -> ConfigurableAppOverridesProvider()
        }
    }
}
