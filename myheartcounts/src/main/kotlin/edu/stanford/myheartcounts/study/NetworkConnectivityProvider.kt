//
// This source file is part of the My Heart Counts Android open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package edu.stanford.myheartcounts.study

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities

/**
 * Whether the device currently has a network connection to download over.
 */
fun interface NetworkConnectivityProvider {

    /**
     * Whether the active network, if any, offers internet access.
     */
    fun isConnected(): Boolean
}

/**
 * Default [NetworkConnectivityProvider] implementation, asking the [ConnectivityManager] about the
 * active network.
 */
class NetworkConnectivityProviderImpl(private val context: Context) : NetworkConnectivityProvider {

    override fun isConnected(): Boolean {
        val manager = context.getSystemService(ConnectivityManager::class.java) ?: return false
        val capabilities = manager.getNetworkCapabilities(manager.activeNetwork) ?: return false
        return capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }
}
