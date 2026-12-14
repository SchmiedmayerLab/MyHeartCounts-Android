//
// This source file is part of the My Heart Counts Android open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package edu.stanford.myheartcounts.healthproviders.ui

import edu.stanford.myheartcounts.healthproviders.HealthProvider
import edu.stanford.myheartcounts.healthproviders.HealthProviderConnection
import edu.stanford.myheartcounts.healthproviders.HealthProviderConnection.Status
import edu.stanford.myheartcounts.healthproviders.HealthProviderConnection.SyncStatus
import edu.stanford.myheartcounts.healthproviders.HealthProviderManagerState
import edu.stanford.myheartcounts.healthproviders.HealthProvidersAction
import edu.stanford.myheartcounts.healthproviders.HealthProvidersInput
import edu.stanford.myheartcounts.healthproviders.HealthProvidersMapperImpl
import kotlinx.coroutines.flow.MutableStateFlow
import org.grovealliance.testing.screenshot.ScreenshotTest
import org.grovealliance.ui.ActionSource
import org.grovealliance.ui.GroveScaffoldState
import org.junit.Test
import java.time.Duration
import java.time.Instant

class HealthProvidersScreenContentScreenshotTest : ScreenshotTest() {
    private val mapper = HealthProvidersMapperImpl()
    private val actionSink = ActionSource<HealthProvidersAction> {}.sink<HealthProvidersAction>()
    private val now = Instant.ofEpochSecond(1_800_000_000)

    @Test
    fun `HealthProvidersScreenContent not connected`() {
        // when / then
        screenshot { content(state = HealthProviderManagerState(connections = emptyList())).Content() }
    }

    @Test
    fun `HealthProvidersScreenContent connected`() {
        // given
        val state = HealthProviderManagerState(
            connections = listOf(
                HealthProviderConnection(
                    provider = HealthProvider.GoogleHealth,
                    status = Status.Connected,
                    lastSyncAt = now.minus(Duration.ofHours(2)),
                    lastSyncStatus = SyncStatus.Ok,
                    initialSyncCompletedAt = now.minus(Duration.ofDays(1)),
                ),
                HealthProviderConnection(provider = HealthProvider.Oura, status = Status.Connected),
                HealthProviderConnection(provider = HealthProvider.Withings, status = Status.Error),
            ),
        )

        // when / then
        screenshot { content(state = state).Content() }
    }

    @Test
    fun `HealthProvidersScreenContent explainer`() {
        // when / then
        screenshot { mapper.mapExplainer(provider = HealthProvider.Withings, actionSink = actionSink).Content() }
    }

    private fun content(state: HealthProviderManagerState) = HealthProvidersScreenContent(
        scaffoldState = GroveScaffoldState(appBar = mapper.mapAppBar(actionSink = actionSink)),
        sections = MutableStateFlow(
            mapper.mapSections(
                input = HealthProvidersInput(state = state, isProcessing = false, now = now, actionSink = actionSink),
            ),
        ),
    )
}
