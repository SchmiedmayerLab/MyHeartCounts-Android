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
import org.grovealliance.ui.AsyncTextButton
import org.grovealliance.ui.ComposableContent
import org.grovealliance.ui.GroveAppBar
import org.grovealliance.ui.GroveErrorLayout
import org.grovealliance.ui.ImageResource
import org.grovealliance.ui.StringResource
import org.grovealliance.ui.groveAppBar
import org.grovealliance.ui.scheduler.TaskActionMenuItem
import org.grovealliance.ui.scheduler.TaskActionsMenu

/**
 * Builds the pages of the electrocardiogram task.
 */
interface ElectrocardiogramTaskMapper {
    /**
     * The instructions for recording an electrocardiogram, with an app bar that closes the task
     * through [onClose] and offers to mark it as complete through [onMarkComplete].
     */
    fun mapInstructions(
        onClose: () -> Unit,
        onMarkComplete: () -> Unit,
    ): ElectrocardiogramTaskPage

    /**
     * The confirmation that the task was marked as complete, left through [onDone].
     */
    fun mapCompleted(onDone: () -> Unit): ElectrocardiogramTaskPage
}

/**
 * One page of the electrocardiogram task: its [appBar] and its [content].
 */
data class ElectrocardiogramTaskPage(
    val appBar: GroveAppBar,
    val content: ComposableContent,
)

/**
 * Builds the pages from the app's string resources.
 */
class ElectrocardiogramTaskMapperImpl : ElectrocardiogramTaskMapper {

    override fun mapInstructions(
        onClose: () -> Unit,
        onMarkComplete: () -> Unit,
    ) = ElectrocardiogramTaskPage(
        appBar = groveAppBar {
            title(MHCStrings.ecg_task_title)
            close { onClose() }
            action(
                content = TaskActionsMenu(
                    icon = ImageResource(
                        image = Icons.Default.MoreHoriz,
                        contentDescription = StringResource(MHCStrings.ecg_task_more),
                    ),
                    items = listOf(
                        TaskActionMenuItem(
                            icon = ImageResource(image = Icons.Default.CheckCircle),
                            title = StringResource(MHCStrings.ecg_task_mark_complete),
                            onClick = onMarkComplete,
                        ),
                    ),
                ),
            )
        },
        content = MarkdownTextLayout(text = StringResource(MHCStrings.ecg_task_instructions)),
    )

    override fun mapCompleted(onDone: () -> Unit) = ElectrocardiogramTaskPage(
        appBar = groveAppBar {
            title(MHCStrings.ecg_task_title)
        },
        content = GroveErrorLayout(
            image = ImageResource(image = Icons.Default.CheckCircle),
            title = StringResource(MHCStrings.ecg_task_completed_title),
            message = StringResource(MHCStrings.ecg_task_completed_message),
            primaryButton = AsyncTextButton(
                title = StringResource(MHCStrings.ecg_task_completed_done),
                action = { onDone() },
            ),
        ),
    )
}
