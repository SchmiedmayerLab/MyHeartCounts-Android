//
// This source file is part of the My Heart Counts Android open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package edu.stanford.myheartcounts.timedtest.ui

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.DirectionsWalk
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import edu.stanford.myheartcounts.timedtest.TimedTestAction
import edu.stanford.myheartcounts.timedtest.TimedTestEvent
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import org.grovealliance.ui.ActionSink
import org.grovealliance.ui.ActionSource
import org.grovealliance.ui.ComposableContent
import org.grovealliance.ui.ConsumeEvents
import org.grovealliance.ui.EventSink
import org.grovealliance.ui.EventSourceFlow
import org.grovealliance.ui.GroveScaffold
import org.grovealliance.ui.GroveScaffoldState
import org.grovealliance.ui.GroveSectionList
import org.grovealliance.ui.ImageResource
import org.grovealliance.ui.StringResource
import org.grovealliance.ui.groveAppBar
import org.grovealliance.ui.groveSectionList
import org.grovealliance.ui.rememberPermissionRequester
import org.grovealliance.ui.theme.GroveTheme
import org.grovealliance.ui.theme.ThemePreviews

/**
 * The timed test screen: its [sections] beneath the app bar. Going back does nothing while
 * [isTestInProgress].
 */
data class TimedTestScreenContent(
    val scaffoldState: GroveScaffoldState,
    val sections: StateFlow<GroveSectionList>,
    val isTestInProgress: StateFlow<Boolean>,
    val events: EventSourceFlow<TimedTestEvent>,
    val actionSink: ActionSink<TimedTestAction>,
) : ComposableContent {

    @Composable
    override fun Content(modifier: Modifier) {
        GroveScaffold(state = scaffoldState) {
            val sections by sections.collectAsStateWithLifecycle()
            val isTestInProgress by isTestInProgress.collectAsStateWithLifecycle()
            BackHandler(enabled = isTestInProgress) {}
            val permissionRequester = rememberPermissionRequester()
            // Grove's requester asks for one permission at a time, but precise location can only be
            // asked for together with approximate location.
            val distancePermissionsLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.RequestMultiplePermissions(),
            ) { actionSink.push(TimedTestAction.DistancePermissionsAnswered) }
            ConsumeEvents(events) { event ->
                when (event) {
                    is TimedTestEvent.RequestPermission -> permissionRequester.request(
                        permission = event.permission,
                        onResult = { actionSink.push(TimedTestAction.PermissionChanged(result = it)) },
                    )
                    is TimedTestEvent.RequestDistancePermissions ->
                        distancePermissionsLauncher.launch(event.permissions.toTypedArray())
                }
            }
            sections.Content(modifier = modifier)
        }
    }
}

private class TimedTestScreenContentPreviewProvider : PreviewParameterProvider<TimedTestScreenContent> {
    private val base = TimedTestScreenContent(
        scaffoldState = GroveScaffoldState(appBar = groveAppBar { close {} }),
        sections = MutableStateFlow(
            groveSectionList {
                section(key = "header") {
                    content(
                        key = "header",
                        content = TimedTestHeader(
                            icon = ImageResource(image = Icons.AutoMirrored.Filled.DirectionsWalk),
                            title = StringResource("6-Minute Walk Test"),
                        ),
                    )
                }
                section(key = "countdown") {
                    content(
                        key = "countdown",
                        content = TimedTestCountdown(
                            remaining = MutableStateFlow(StringResource("5:42")),
                            message = StringResource("Your test is in progress. Keep going until your phone vibrates."),
                        ),
                    )
                }
            },
        ),
        isTestInProgress = MutableStateFlow(true),
        events = EventSink<TimedTestEvent>().source(),
        actionSink = ActionSource<TimedTestAction> {}.sink(),
    )
    override val values = sequenceOf(base)
}

@ThemePreviews
@Composable
private fun Preview(@PreviewParameter(TimedTestScreenContentPreviewProvider::class) content: TimedTestScreenContent) {
    GroveTheme { content.Content() }
}
