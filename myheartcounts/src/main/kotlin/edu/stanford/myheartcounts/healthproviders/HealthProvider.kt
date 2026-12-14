//
// This source file is part of the My Heart Counts Android open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package edu.stanford.myheartcounts.healthproviders

import androidx.annotation.StringRes
import edu.stanford.myheartcounts.MHCStrings

/**
 * A third-party service the participant can connect, so that the backend imports their data from
 * the service's servers.
 *
 * @property id The identifier the backend knows the provider by, in its connection documents,
 * callables and redirects.
 * @property displayName The vendor's official name. Intentionally not localized.
 * @property receivesPushUpdates Whether the provider notifies the backend about new data, as
 * opposed to the backend only fetching it periodically.
 * @property sharedData The kinds of data the study receives from the provider.
 * @property connectionHint A hint shown while the provider is not connected, if any.
 * @property requestedScopes The OAuth scopes the backend requests, for providers that let the
 * participant grant only some of them. Granted scopes are matched by suffix, since the backend may
 * store them as full scope URLs.
 */
enum class HealthProvider(
    val id: String,
    val displayName: String,
    val receivesPushUpdates: Boolean,
    @StringRes val sharedData: Int,
    @StringRes val connectionHint: Int?,
    val requestedScopes: Set<String>,
) {
    GoogleHealth(
        id = "googleHealth",
        displayName = "Google Health",
        receivesPushUpdates = false,
        sharedData = MHCStrings.health_provider_shared_data_google_health,
        connectionHint = MHCStrings.health_provider_hint_google_health,
        requestedScopes = setOf(
            "googlehealth.activity_and_fitness.readonly",
            "googlehealth.health_metrics_and_measurements.readonly",
            "googlehealth.sleep.readonly",
        ),
    ),
    Oura(
        id = "oura",
        displayName = "Oura",
        receivesPushUpdates = true,
        sharedData = MHCStrings.health_provider_shared_data_oura,
        connectionHint = MHCStrings.health_provider_hint_oura,
        requestedScopes = emptySet(),
    ),
    Withings(
        id = "withings",
        displayName = "Withings",
        receivesPushUpdates = true,
        sharedData = MHCStrings.health_provider_shared_data_withings,
        connectionHint = null,
        requestedScopes = emptySet(),
    ),
    ;

    companion object {
        /**
         * The provider the backend knows as [id], or `null` if this version of the app doesn't
         * know it.
         */
        fun fromId(id: String?): HealthProvider? = entries.firstOrNull { it.id == id }
    }
}
