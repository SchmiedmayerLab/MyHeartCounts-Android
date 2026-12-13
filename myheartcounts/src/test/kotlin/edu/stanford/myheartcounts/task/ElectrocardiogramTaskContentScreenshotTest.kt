//
// This source file is part of the My Heart Counts Android open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package edu.stanford.myheartcounts.task

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.MoreHoriz
import edu.stanford.myheartcounts.MHCStrings
import edu.stanford.myheartcounts.task.ui.MarkdownTextLayout
import kotlinx.coroutines.flow.MutableStateFlow
import org.grovealliance.testing.screenshot.ScreenshotTest
import org.grovealliance.ui.AsyncTextButton
import org.grovealliance.ui.GroveErrorLayout
import org.grovealliance.ui.GroveScaffoldState
import org.grovealliance.ui.ImageResource
import org.grovealliance.ui.StringResource
import org.grovealliance.ui.groveAppBar
import org.grovealliance.ui.scheduler.TaskActionMenuItem
import org.grovealliance.ui.scheduler.TaskActionsMenu
import org.junit.Test

class ElectrocardiogramTaskContentScreenshotTest : ScreenshotTest() {

    @Test
    fun `ElectrocardiogramTaskContent instructions`() {
        // given
        val content = ElectrocardiogramTaskContent(
            scaffoldState = GroveScaffoldState(
                appBar = groveAppBar {
                    title(resId = MHCStrings.ecg_task_title)
                    close {}
                    action(
                        content = TaskActionsMenu(
                            icon = ImageResource(image = Icons.Default.MoreHoriz),
                            items = listOf(
                                TaskActionMenuItem(
                                    icon = ImageResource(image = Icons.Default.CheckCircle),
                                    title = StringResource(MHCStrings.ecg_task_mark_complete),
                                    onClick = {},
                                ),
                            ),
                        ),
                    )
                },
            ),
            page = MutableStateFlow(MarkdownTextLayout(text = StringResource(MHCStrings.ecg_task_instructions))),
        )

        // when / then
        screenshot { content.Content() }
    }

    @Test
    fun `ElectrocardiogramTaskContent completed`() {
        // given
        val content = ElectrocardiogramTaskContent(
            scaffoldState = GroveScaffoldState(
                appBar = groveAppBar {
                    title(resId = MHCStrings.ecg_task_title)
                },
            ),
            page = MutableStateFlow(
                GroveErrorLayout(
                    image = ImageResource(image = Icons.Default.CheckCircle),
                    title = StringResource(MHCStrings.ecg_task_completed_title),
                    message = StringResource(MHCStrings.ecg_task_completed_message),
                    primaryButton = AsyncTextButton(
                        title = StringResource(MHCStrings.ecg_task_completed_done),
                        action = {},
                    ),
                ),
            ),
        )

        // when / then
        screenshot { content.Content() }
    }
}
