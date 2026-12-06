//
// This source file is part of the My Heart Counts Android open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package edu.stanford.myheartcounts.dashboard.pastdata.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.DirectionsWalk
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import org.grovealliance.ui.ComposableContent
import org.grovealliance.ui.GroveSectionList
import org.grovealliance.ui.ImageResource
import org.grovealliance.ui.ItemDisplayRow
import org.grovealliance.ui.StringResource
import org.grovealliance.ui.groveSectionList
import org.grovealliance.ui.horizontalSlideBackward
import org.grovealliance.ui.horizontalSlideForward
import org.grovealliance.ui.theme.GroveTheme
import org.grovealliance.ui.theme.ThemePreviews

/**
 * The [list] of tests to take and past results, replaced by the open result's [details] while one
 * is open, which slide in over the list and back out again. Going back from the details calls
 * [onBack]; the list keeps its scroll position meanwhile.
 */
data class PastTimedWalkTestResultsLayout(
    val list: StateFlow<GroveSectionList>,
    val details: StateFlow<GroveSectionList?>,
    val onBack: () -> Unit,
) : ComposableContent {

    @Composable
    override fun Content(modifier: Modifier) {
        val list by list.collectAsStateWithLifecycle()
        val details by details.collectAsStateWithLifecycle()
        val listState = rememberSaveableStateHolder()
        BackHandler(enabled = details != null, onBack = onBack)
        AnimatedContent(
            modifier = modifier,
            targetState = details,
            transitionSpec = {
                if (targetState != null) horizontalSlideForward else horizontalSlideBackward
            },
            label = "pastTimedWalkTestResultsPage",
        ) { shown ->
            if (shown == null) {
                listState.SaveableStateProvider(key = LIST_STATE_KEY) {
                    list.Content(modifier = Modifier.fillMaxSize())
                }
            } else {
                shown.Content(modifier = Modifier.fillMaxSize())
            }
        }
    }

    private companion object {
        const val LIST_STATE_KEY = "list"
    }
}

private class PastTimedWalkTestResultsLayoutPreviewProvider :
    PreviewParameterProvider<PastTimedWalkTestResultsLayout> {
    override val values = sequenceOf(
        PastTimedWalkTestResultsLayout(
            list = MutableStateFlow(
                groveSectionList {
                    section(key = "past") {
                        title("Past Tests")
                        card(key = "past") {
                            row(
                                key = "1",
                                content = ItemDisplayRow(
                                    leadingImage = ImageResource(image = Icons.AutoMirrored.Filled.DirectionsWalk),
                                    label = StringResource("6-Minute Walk Test"),
                                    value = StringResource("1/1/26, 9:00 AM"),
                                    showArrow = true,
                                    onClick = {},
                                ),
                            )
                        }
                    }
                },
            ),
            details = MutableStateFlow(null),
            onBack = {},
        ),
    )
}

@ThemePreviews
@Composable
private fun Preview(
    @PreviewParameter(PastTimedWalkTestResultsLayoutPreviewProvider::class) content: PastTimedWalkTestResultsLayout,
) {
    GroveTheme { content.Content() }
}
