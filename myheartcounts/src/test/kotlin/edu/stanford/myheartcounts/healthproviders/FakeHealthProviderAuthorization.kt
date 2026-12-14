//
// This source file is part of the My Heart Counts Android open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package edu.stanford.myheartcounts.healthproviders

class FakeHealthProviderAuthorization(
    var callbackUrl: String? = null,
) : HealthProviderAuthorization {

    val authorizedUrls = mutableListOf<String>()

    override suspend fun authorize(url: String): String? {
        authorizedUrls += url
        return callbackUrl
    }

    override fun handleRedirect(url: String): Boolean = false

    override fun onAppBackgrounded() = Unit

    override fun onAppForegrounded() = Unit
}
