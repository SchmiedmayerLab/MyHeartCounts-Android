//
// This source file is part of the My Heart Counts Android open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package edu.stanford.myheartcounts.healthproviders

import edu.stanford.myheartcounts.healthproviders.ui.HealthProviderExplainerSheet
import org.grovealliance.ui.ActionSink
import org.grovealliance.ui.GroveAlertDialog

/**
 * The real mapper, remembering the sheets and dialogs it built, since the scaffold hands them back
 * wrapped.
 */
class RecordingHealthProvidersMapper(
    private val delegate: HealthProvidersMapper = HealthProvidersMapperImpl(),
) : HealthProvidersMapper by delegate {

    var explainer: HealthProviderExplainerSheet? = null
        private set
    var explainerActionSink: ActionSink<HealthProvidersAction>? = null
        private set
    val dialogs = mutableListOf<GroveAlertDialog>()

    override fun mapExplainer(provider: HealthProvider, actionSink: ActionSink<HealthProvidersAction>) =
        delegate.mapExplainer(provider = provider, actionSink = actionSink).also {
            explainer = it
            explainerActionSink = actionSink
        }

    override fun mapReconnectDialog(provider: HealthProvider, actionSink: ActionSink<HealthProvidersAction>) =
        delegate.mapReconnectDialog(provider = provider, actionSink = actionSink).also { dialogs += it }

    override fun mapDisconnectDialog(provider: HealthProvider, actionSink: ActionSink<HealthProvidersAction>) =
        delegate.mapDisconnectDialog(provider = provider, actionSink = actionSink).also { dialogs += it }

    override fun mapConnectedDialog(provider: HealthProvider) =
        delegate.mapConnectedDialog(provider = provider).also { dialogs += it }
}
