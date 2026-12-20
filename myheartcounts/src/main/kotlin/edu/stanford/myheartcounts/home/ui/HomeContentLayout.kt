//
// This source file is part of the My Heart Counts Android open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package edu.stanford.myheartcounts.home.ui

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Assignment
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import edu.stanford.myheartcounts.ui.ExternalLink
import edu.stanford.myheartcounts.ui.ExternalLinkRow
import org.grovealliance.ui.AsyncTextButton
import org.grovealliance.ui.GroveSection
import org.grovealliance.ui.GroveSectionListLayout
import org.grovealliance.ui.ImageResource
import org.grovealliance.ui.StringResource
import org.grovealliance.ui.groveSection
import org.grovealliance.ui.groveSectionList
import org.grovealliance.ui.scheduler.MissedTasksRow
import org.grovealliance.ui.scheduler.NoTasksContent
import org.grovealliance.ui.scheduler.NudgeBanner
import org.grovealliance.ui.scheduler.PromptedActionsCard
import org.grovealliance.ui.scheduler.TaskListHeader
import org.grovealliance.ui.scheduler.TaskTile
import org.grovealliance.ui.scheduler.TaskTileHeader
import org.grovealliance.ui.theme.GroveTheme
import org.grovealliance.ui.theme.ThemePreviews

/**
 * The Home tab's parts, top to bottom. A part that is `null` is not shown.
 *
 * @param alwaysAvailable the tasks that may be performed at any time
 */
data class HomeContentLayout(
    val nudge: NudgeBanner?,
    val promptedActions: PromptedActionsCard?,
    val header: TaskListHeader,
    val tasks: Tasks,
    val alwaysAvailable: GroveSection?,
    val missedTasks: MissedTasksRow?,
    val learnMore: ExternalLink,
) : GroveSectionListLayout {

    /**
     * Today's tasks, or what stands in for them.
     */
    sealed interface Tasks {
        /**
         * The task tiles of [section].
         */
        data class Scheduled(val section: GroveSection) : Tasks

        /**
         * There are no tasks, as [message] states.
         */
        data class Empty(val message: NoTasksContent) : Tasks
    }

    override val sectionList = groveSectionList {
        section(key = "overview") {
            nudge?.let { content(key = "nudge", content = it) }
            promptedActions?.let { content(key = "prompted-actions", content = it) }
            content(key = "header", content = header)
        }
        when (tasks) {
            is Tasks.Scheduled -> section(tasks.section)
            is Tasks.Empty -> section(key = "empty") { content(key = "empty", content = tasks.message) }
        }
        alwaysAvailable?.let { section(it) }
        section(key = "more") {
            missedTasks?.let { content(key = "missed-tasks", content = it) }
            card(key = "learn-more") { row(key = "learn-more", content = ExternalLinkRow(link = learnMore)) }
        }
    }
}

private class HomeContentLayoutPreviewProvider : PreviewParameterProvider<HomeContentLayout> {
    private val base = HomeContentLayout(
        nudge = null,
        promptedActions = null,
        header = TaskListHeader(title = StringResource("Today's Tasks")),
        tasks = HomeContentLayout.Tasks.Scheduled(
            section = groveSection(key = "today") {
                content(
                    key = "diet",
                    content = TaskTile(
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
                    ),
                )
            },
        ),
        alwaysAvailable = null,
        missedTasks = null,
        learnMore = ExternalLink(
            text = StringResource("About the My Heart Counts Study"),
            onClicked = {},
        ),
    )

    override val values = sequenceOf(
        base,
        base.copy(
            nudge = NudgeBanner(
                title = StringResource("Keep moving"),
                message = StringResource("You are close to your step goal for today."),
            ),
            promptedActions = PromptedActionsCard(
                icons = listOf(ImageResource(image = Icons.Default.Badge)),
                title = StringResource("Complete Your Study Setup"),
                subtitle = StringResource("1 recommended step to get the most out of the study"),
                onClick = {},
            ),
            missedTasks = MissedTasksRow(
                icon = ImageResource(image = Icons.Default.CalendarMonth),
                title = StringResource("Missed Tasks"),
                subtitle = StringResource("3 missed tasks in the past 2 weeks"),
                onClick = {},
            ),
        ),
        base.copy(
            tasks = HomeContentLayout.Tasks.Empty(
                message = NoTasksContent(
                    icon = ImageResource(image = Icons.Default.CheckCircle),
                    title = StringResource("No Tasks Today"),
                ),
            ),
        ),
    )
}

@ThemePreviews
@Composable
private fun Preview(@PreviewParameter(HomeContentLayoutPreviewProvider::class) layout: HomeContentLayout) {
    GroveTheme { layout.Content() }
}
