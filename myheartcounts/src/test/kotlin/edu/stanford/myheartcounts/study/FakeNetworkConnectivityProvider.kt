//
// This source file is part of the My Heart Counts Android open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package edu.stanford.myheartcounts.study

/**
 * A [NetworkConnectivityProvider] that is connected until [setConnected] says otherwise.
 */
class FakeNetworkConnectivityProvider : NetworkConnectivityProvider {
    private var connected = true

    override fun isConnected(): Boolean = connected

    /**
     * Sets whether the device has a network connection.
     */
    fun setConnected(isConnected: Boolean) {
        connected = isConnected
    }
}
