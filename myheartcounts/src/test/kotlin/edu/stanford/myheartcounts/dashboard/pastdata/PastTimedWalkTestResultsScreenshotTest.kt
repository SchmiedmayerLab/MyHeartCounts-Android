//
// This source file is part of the My Heart Counts Android open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package edu.stanford.myheartcounts.dashboard.pastdata

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.DirectionsRun
import androidx.compose.material.icons.automirrored.filled.DirectionsWalk
import androidx.compose.ui.graphics.vector.ImageVector
import edu.stanford.myheartcounts.MHCStrings
import edu.stanford.myheartcounts.dashboard.pastdata.ui.PastTimedWalkTestResultsLayout
import kotlinx.coroutines.flow.MutableStateFlow
import org.grovealliance.testing.screenshot.ScreenshotTest
import org.grovealliance.ui.GroveCardBuilderScope
import org.grovealliance.ui.ImageResource
import org.grovealliance.ui.ItemDisplayRow
import org.grovealliance.ui.StringResource
import org.grovealliance.ui.groveSectionList
import org.junit.Test

class PastTimedWalkTestResultsScreenshotTest : ScreenshotTest() {

    @Test
    fun `PastTimedWalkTestResults screen`() {
        // given
        val layout = PastTimedWalkTestResultsLayout(
            list = MutableStateFlow(
                groveSectionList {
                    section(key = "new-test") {
                        title(MHCStrings.timed_test_past_new_test)
                        card(key = "new-test") {
                            row(
                                key = "walk",
                                icon = Icons.AutoMirrored.Filled.DirectionsWalk,
                                label = MHCStrings.always_available_six_minute_walk_title,
                                value = null,
                            )
                            row(
                                key = "run",
                                icon = Icons.AutoMirrored.Filled.DirectionsRun,
                                label = MHCStrings.always_available_twelve_minute_run_title,
                                value = null,
                            )
                        }
                    }
                    section(key = "past-tests") {
                        title(MHCStrings.timed_test_past_tests)
                        card(key = "past-tests") {
                            row(
                                key = "1",
                                icon = Icons.AutoMirrored.Filled.DirectionsWalk,
                                label = MHCStrings.always_available_six_minute_walk_title,
                                value = "1/8/26",
                            )
                            row(
                                key = "2",
                                icon = Icons.AutoMirrored.Filled.DirectionsRun,
                                label = MHCStrings.always_available_twelve_minute_run_title,
                                value = "1/1/26",
                            )
                        }
                    }
                },
            ),
            details = MutableStateFlow(null),
            onBack = {},
        )

        // when / then
        screenshot { layout.Content() }
    }

    private fun GroveCardBuilderScope.row(
        key: String,
        icon: ImageVector,
        label: Int,
        value: String?,
    ) = row(
        key = key,
        content = ItemDisplayRow(
            leadingImage = ImageResource(image = icon),
            label = StringResource(label),
            value = value?.let { StringResource(it) },
            showArrow = true,
            onClick = {},
        ),
    )
}
