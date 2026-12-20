//
// This source file is part of the My Heart Counts Android open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package edu.stanford.myheartcounts.task.ui

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Assignment
import androidx.compose.material.icons.filled.Celebration
import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import org.grovealliance.ui.AsyncTextButton
import org.grovealliance.ui.GroveSection
import org.grovealliance.ui.GroveSectionListLayout
import org.grovealliance.ui.ImageResource
import org.grovealliance.ui.StringResource
import org.grovealliance.ui.groveSection
import org.grovealliance.ui.groveSectionList
import org.grovealliance.ui.scheduler.NoTasksContent
import org.grovealliance.ui.scheduler.TaskListHeader
import org.grovealliance.ui.scheduler.TaskTile
import org.grovealliance.ui.scheduler.TaskTileHeader
import org.grovealliance.ui.theme.GroveTheme
import org.grovealliance.ui.theme.ThemePreviews

/**
 * A list of the participant's tasks, top to bottom.
 *
 * @param alwaysAvailable the tasks that may be performed at any time, or `null` when none are offered
 */
data class TaskListLayout(
    val header: TaskListHeader,
    val tasks: Tasks,
    val alwaysAvailable: GroveSection?,
) : GroveSectionListLayout {

    /**
     * The tasks to show, or what stands in for them.
     */
    sealed interface Tasks {
        /**
         * The [sections] of task tiles.
         */
        data class Scheduled(val sections: List<GroveSection>) : Tasks

        /**
         * There are no tasks, as [message] states.
         */
        data class Empty(val message: NoTasksContent) : Tasks
    }

    override val sectionList = groveSectionList {
        section(key = "header") { content(key = "header", content = header) }
        when (tasks) {
            is Tasks.Scheduled -> sections(tasks.sections)
            is Tasks.Empty -> section(key = "empty") { content(key = "empty", content = tasks.message) }
        }
        alwaysAvailable?.let { section(it) }
    }
}

private class TaskListLayoutPreviewProvider : PreviewParameterProvider<TaskListLayout> {
    private val tile = TaskTile(
        header = TaskTileHeader(
            icon = ImageResource(image = Icons.AutoMirrored.Filled.Assignment),
            title = StringResource("Diet"),
            categoryLabel = StringResource("Questionnaire"),
            timing = StringResource("9:00 AM"),
        ),
        instructions = StringResource("A general diet assessment"),
        action = AsyncTextButton(
            title = StringResource("Answer Survey"),
            action = {},
        ),
    )
    private val base = TaskListLayout(
        header = TaskListHeader(title = StringResource("Next 2 Weeks")),
        tasks = TaskListLayout.Tasks.Scheduled(
            sections = listOf(
                groveSection(key = "day") {
                    title("January 1, 2026")
                    content(key = "diet", content = tile)
                },
            ),
        ),
        alwaysAvailable = null,
    )

    override val values = sequenceOf(
        base,
        base.copy(
            tasks = TaskListLayout.Tasks.Empty(
                message = NoTasksContent(
                    icon = ImageResource(image = Icons.Default.Celebration),
                    title = StringResource("No Upcoming Tasks"),
                ),
            ),
            alwaysAvailable = groveSection(key = "always-available") {
                title("Other Tasks")
                content(key = "diet", content = tile)
            },
        ),
    )
}

@ThemePreviews
@Composable
private fun Preview(@PreviewParameter(TaskListLayoutPreviewProvider::class) layout: TaskListLayout) {
    GroveTheme { layout.Content() }
}
