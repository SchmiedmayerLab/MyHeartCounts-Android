//
// This source file is part of the My Heart Counts Android open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package edu.stanford.myheartcounts.timedtest

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.DirectionsRun
import edu.stanford.myheartcounts.MHCStrings
import edu.stanford.myheartcounts.timedtest.ui.TimedTestCountdown
import edu.stanford.myheartcounts.timedtest.ui.TimedTestHeader
import edu.stanford.myheartcounts.ui.ExternalLink
import edu.stanford.myheartcounts.ui.TextRow
import kotlinx.coroutines.flow.MutableStateFlow
import org.grovealliance.testing.screenshot.ScreenshotTest
import org.grovealliance.ui.AsyncTextButton
import org.grovealliance.ui.CardRow
import org.grovealliance.ui.GroveSectionListBuilderScope
import org.grovealliance.ui.ImageResource
import org.grovealliance.ui.ItemDisplayRow
import org.grovealliance.ui.StringResource
import org.grovealliance.ui.groveSectionList
import org.junit.Test

class TimedTestScreenshotTest : ScreenshotTest() {

    @Test
    fun `TimedTest screen`() {
        // given
        val sections = groveSectionList {
            header()
            countdown()
            result()
            instructions()
            problem()
            section(key = "start") {
                content(
                    key = "start",
                    content = AsyncTextButton(
                        title = StringResource(MHCStrings.timed_test_restart),
                        action = {},
                    ),
                )
            }
        }

        // when / then
        screenshot { sections.Content() }
    }

    private fun GroveSectionListBuilderScope.header() = section(key = "header") {
        content(
            key = "header",
            content = TimedTestHeader(
                icon = ImageResource(image = Icons.AutoMirrored.Filled.DirectionsRun),
                title = StringResource(MHCStrings.always_available_twelve_minute_run_title),
            ),
        )
    }

    private fun GroveSectionListBuilderScope.countdown() = section(key = "countdown") {
        content(
            key = "countdown",
            content = TimedTestCountdown(
                remaining = MutableStateFlow(StringResource("11:42")),
                message = StringResource(MHCStrings.timed_test_running),
            ),
        )
    }

    private fun GroveSectionListBuilderScope.result() = section(key = "result") {
        title(MHCStrings.timed_test_complete)
        card(key = "result") {
            rows(
                listOf(
                    row(
                        label = MHCStrings.timed_test_result_date,
                        value = StringResource("1/1/26, 9:00 AM"),
                    ),
                    row(
                        label = MHCStrings.timed_test_result_steps,
                        value = StringResource("1,980"),
                    ),
                    row(
                        label = MHCStrings.timed_test_result_distance,
                        value = StringResource(MHCStrings.timed_test_result_meters, "2,190"),
                    ),
                    row(
                        label = MHCStrings.timed_test_result_vo2_max,
                        value = StringResource(MHCStrings.timed_test_result_vo2_max_value, "37.7"),
                    ),
                ),
            )
        }
    }

    private fun GroveSectionListBuilderScope.instructions() = section(key = "instructions") {
        card(key = "instructions") {
            row(
                key = "purpose",
                content = TextRow(text = StringResource(MHCStrings.timed_test_run_purpose)),
            )
            row(
                key = "warm-up",
                content = TextRow(text = StringResource(MHCStrings.timed_test_run_warm_up)),
            )
            row(
                key = "how-to",
                content = TextRow(text = StringResource(MHCStrings.timed_test_run_how_to)),
            )
            row(
                key = "reference",
                content = ExternalLink(
                    text = StringResource(MHCStrings.timed_test_reference),
                    onClicked = {},
                ),
            )
        }
        footer(MHCStrings.timed_test_warning)
    }

    private fun GroveSectionListBuilderScope.problem() = section(key = "problem") {
        card(key = "problem") {
            row(
                key = "text",
                content = TextRow(text = StringResource(MHCStrings.timed_test_missing_permission)),
            )
            row(
                key = "link",
                content = ExternalLink(
                    text = StringResource(MHCStrings.timed_test_open_settings),
                    onClicked = {},
                ),
            )
        }
    }

    private fun row(label: Int, value: StringResource) = CardRow(
        key = label.toString(),
        content = ItemDisplayRow(
            leadingImage = null,
            label = StringResource(label),
            value = value,
        ),
    )
}
