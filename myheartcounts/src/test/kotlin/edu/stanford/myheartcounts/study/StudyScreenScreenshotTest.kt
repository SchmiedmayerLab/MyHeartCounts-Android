//
// This source file is part of the My Heart Counts Android open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package edu.stanford.myheartcounts.study

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Assignment
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.MilitaryTech
import edu.stanford.myheartcounts.MHCStrings
import edu.stanford.myheartcounts.home.HomeLayoutState
import edu.stanford.myheartcounts.home.HomeScreenContent
import edu.stanford.myheartcounts.home.ui.HomeContentLayout
import edu.stanford.myheartcounts.ui.ExternalLink
import kotlinx.coroutines.flow.MutableStateFlow
import org.grovealliance.testing.screenshot.ScreenshotTest
import org.grovealliance.ui.AsyncTextButton
import org.grovealliance.ui.GroveScaffold
import org.grovealliance.ui.GroveScaffoldState
import org.grovealliance.ui.ImageResource
import org.grovealliance.ui.StringResource
import org.grovealliance.ui.groveAppBar
import org.grovealliance.ui.groveFloatingNavBar
import org.grovealliance.ui.groveSection
import org.grovealliance.ui.scheduler.MissedTasksRow
import org.grovealliance.ui.scheduler.NudgeBanner
import org.grovealliance.ui.scheduler.PromptedActionsCard
import org.grovealliance.ui.scheduler.TaskListHeader
import org.grovealliance.ui.scheduler.TaskTile
import org.grovealliance.ui.scheduler.TaskTileHeader
import org.junit.Test

class StudyScreenScreenshotTest : ScreenshotTest() {

    @Test
    fun `StudyScreen with home screenshot`() {
        // given
        val scaffoldState = GroveScaffoldState(navBar = navBar)

        // when / then
        screenshot {
            GroveScaffold(state = scaffoldState) { homeScreen.Content() }
        }
    }

    private val navBar = groveFloatingNavBar(selectedIndex = MutableStateFlow(StudyTab.Home.ordinal)) {
        StudyTab.entries.forEach { tab ->
            item(
                title = StringResource(tab.label),
                image = ImageResource(tab.icon),
            ) {}
        }
    }

    private val article = TaskTile(
        header = TaskTileHeader(
            icon = ImageResource(image = Icons.Default.Description),
            title = StringResource("Welcome to My Heart Counts"),
            categoryLabel = StringResource(MHCStrings.task_category_informational),
        ),
        instructions = StringResource("Learn about the study"),
        action = AsyncTextButton(
            title = StringResource(MHCStrings.task_action_read_article),
            action = {},
        ),
    )

    private val survey = TaskTile(
        header = TaskTileHeader(
            icon = ImageResource(image = Icons.AutoMirrored.Filled.Assignment),
            title = StringResource("Diet"),
            categoryLabel = StringResource(MHCStrings.task_category_questionnaire),
            timing = StringResource("9:00 AM"),
        ),
        instructions = StringResource("A general diet assessment"),
        action = AsyncTextButton(
            title = StringResource(MHCStrings.task_action_answer_survey),
            action = {},
        ),
    )

    private val homeLayout = HomeContentLayout(
        nudge = NudgeBanner(
            title = StringResource("Great week of walking!"),
            message = StringResource("You averaged over 9,000 steps a day this week."),
        ),
        promptedActions = PromptedActionsCard(
            icons = listOf(ImageResource(image = Icons.Default.Badge)),
            title = StringResource(MHCStrings.prompted_actions_card_title),
            subtitle = StringResource("1 recommended step to get the most out of the study"),
            onClick = {},
        ),
        header = TaskListHeader(title = StringResource(MHCStrings.home_todays_tasks)),
        tasks = HomeContentLayout.Tasks.Scheduled(
            section = groveSection(key = "today") {
                content(key = "article", content = article)
                content(key = "survey", content = survey)
            },
        ),
        alwaysAvailable = null,
        missedTasks = MissedTasksRow(
            icon = ImageResource(image = Icons.Default.CalendarMonth),
            title = StringResource(MHCStrings.home_missed_tasks_title),
            subtitle = StringResource("3 missed tasks in the past 2 weeks"),
            onClick = {},
        ),
        learnMore = ExternalLink(
            text = StringResource(MHCStrings.home_learn_more),
            onClicked = {},
        ),
    )

    private val homeScreen = HomeScreenContent(
        scaffoldState = GroveScaffoldState(
            appBar = groveAppBar {
                centerAlign(value = false)
                title(MHCStrings.app_name)
                action(imageResource = ImageResource(image = Icons.Default.MilitaryTech)) {}
                action(imageResource = ImageResource(image = Icons.Default.AccountCircle)) {}
            },
        ),
        state = MutableStateFlow(HomeLayoutState.Content(layout = homeLayout)),
    )
}
