//
// This source file is part of the My Heart Counts Android open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package edu.stanford.myheartcounts.firebase

import edu.stanford.myheartcounts.model.Country

/**
 * An [MHCFirebaseRegionInitializer] that initializes nothing: [initialize] reports success, and
 * [initializeForLaunch] returns the result set through [setLaunchResult], success until then.
 */
class FakeMHCFirebaseRegionInitializer : MHCFirebaseRegionInitializer {
    private var launchResult: Result<Unit> = Result.success(Unit)

    override fun initialize(country: Country): Boolean = true

    override fun initializeForLaunch(): Result<Unit> = launchResult

    /**
     * Sets the result [initializeForLaunch] returns.
     */
    fun setLaunchResult(result: Result<Unit>) {
        launchResult = result
    }
}
