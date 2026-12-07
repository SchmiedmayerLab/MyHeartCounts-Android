//
// This source file is part of the My Heart Counts Android open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package edu.stanford.myheartcounts.task

import com.google.common.truth.Truth.assertThat
import edu.stanford.myheartcounts.featureflag.FakeFeatureFlags
import edu.stanford.myheartcounts.featureflag.FeatureFlag
import edu.stanford.myheartcounts.navigation.FakeNavigator
import edu.stanford.myheartcounts.navigation.MHCRoute
import edu.stanford.myheartcounts.navigation.NavigationEvent
import edu.stanford.myheartcounts.study.FakeStudyArticleSource
import edu.stanford.myheartcounts.study.FakeStudyVariantProvider
import edu.stanford.myheartcounts.timedtest.TimedTestCompletion
import edu.stanford.myheartcounts.timedtest.TimedTestLauncherImpl
import edu.stanford.myheartcounts.timedtest.TimedTestRequestFixtures
import edu.stanford.myheartcounts.ui.ArticleMapperImpl
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.grovealliance.core.coroutines.CoroutinesLauncher
import org.grovealliance.core.foundation.FakeTimeProvider
import org.grovealliance.scheduler.Event
import org.grovealliance.scheduler.FakeScheduler
import org.grovealliance.scheduler.TaskContext
import org.grovealliance.scheduler.fixtures.EventFixtures
import org.grovealliance.scheduler.fixtures.TaskFixtures
import org.grovealliance.study.ScheduledTaskAction
import org.grovealliance.study.ScheduledTaskActionKey
import org.grovealliance.study.fixtures.ScheduledTaskActionFixtures
import org.grovealliance.studydefinition.TimedWalkingTestConfiguration
import org.grovealliance.ui.MutableGroveScaffoldState
import org.junit.Test

class EventPerformerTest {

    private val navigator = FakeNavigator()
    private val requestMapper = QuestionnaireRequestMapperImpl()
    private val scheduler = FakeScheduler()
    private val featureFlags = FakeFeatureFlags().apply { setEnabled(flag = FeatureFlag.TimedWalkTest, enabled = true) }
    private val performer = EventPerformerImpl(
        articleSource = FakeStudyArticleSource(),
        articleMapper = ArticleMapperImpl(
            timeProvider = FakeTimeProvider(),
            variantProvider = FakeStudyVariantProvider(),
        ),
        navigator = navigator,
        requestMapper = requestMapper,
        scheduler = scheduler,
        timedTestLauncher = TimedTestLauncherImpl(
            navigator = navigator,
            featureFlags = featureFlags,
        ),
    )

    @Test
    fun `opens the questionnaire of an event, leaving its completion to the submit`() = runTest {
        // given
        val event = eventWith(action = ScheduledTaskActionFixtures.createAnswerQuestionnaire())

        // when
        performer.perform(
            event = event,
            completesEvent = true,
            scaffoldState = scaffoldState(),
        )

        // then
        val request = QuestionnaireRequest.ScheduledEvent(
            taskId = event.task.id,
            occurrenceStartMillis = event.occurrence.start.toEpochMilli(),
            completesEvent = true,
        )
        assertThat(navigator.pushedEvents).containsExactly(
            NavigationEvent.NavigateTo(route = MHCRoute.Questionnaire(questionnaireId = requestMapper.mapId(request = request))),
        )
        assertThat(scheduler.outcomes).isEmpty()
    }

    @Test
    fun `opens a questionnaire that does not complete its event when asked not to`() = runTest {
        // given
        val event = eventWith(action = ScheduledTaskActionFixtures.createAnswerQuestionnaire())

        // when
        performer.perform(
            event = event,
            completesEvent = false,
            scaffoldState = scaffoldState(),
        )

        // then
        val route = navigator.pushedEvents.filterIsInstance<NavigationEvent.NavigateTo>().single().route as MHCRoute.Questionnaire
        val request = requestMapper.mapRequest(id = route.questionnaireId).getOrThrow() as QuestionnaireRequest.ScheduledEvent
        assertThat(request.completesEvent).isFalse()
    }

    @Test
    fun `performs nothing for a task without a performer`() = runTest {
        // when
        performer.perform(
            event = eventWith(action = ScheduledTaskActionFixtures.createPerformCustomActiveTask()),
            completesEvent = true,
            scaffoldState = scaffoldState(),
        )
        performer.perform(task = AlwaysAvailableTask.ELECTROCARDIOGRAM)

        // then
        assertThat(navigator.pushedEvents).isEmpty()
        assertThat(scheduler.outcomes).isEmpty()
    }

    @Test
    fun `opens a timed test, which completes its event by itself`() = runTest {
        // given
        val action = ScheduledTaskActionFixtures.createPromptTimedWalkingTest()
        val event = eventWith(action = action)

        // when
        performer.perform(
            event = event,
            completesEvent = true,
            scaffoldState = scaffoldState(),
        )

        // then
        assertThat(navigator.pushedEvents).containsExactly(
            opening(
                test = action.component.test,
                completion = TimedTestCompletion.ScheduledTask(
                    taskId = event.task.id,
                    occurrenceStart = event.occurrence.start,
                ),
            ),
        )
        assertThat(scheduler.outcomes).isEmpty()
    }

    @Test
    fun `opens a timed test chosen at any time for the next matching event`() {
        // when
        performer.perform(task = AlwaysAvailableTask.SIX_MINUTE_WALK)

        // then
        assertThat(navigator.pushedEvents).containsExactly(
            opening(
                test = requireNotNull(AlwaysAvailableTask.SIX_MINUTE_WALK.timedTest),
                completion = TimedTestCompletion.NextMatchingTask,
            ),
        )
    }

    @Test
    fun `opens no timed test while they are not available`() {
        // given
        featureFlags.setEnabled(flag = FeatureFlag.TimedWalkTest, enabled = false)

        // when
        performer.perform(task = AlwaysAvailableTask.SIX_MINUTE_WALK)

        // then
        assertThat(navigator.pushedEvents).isEmpty()
    }

    private fun opening(test: TimedWalkingTestConfiguration, completion: TimedTestCompletion) = NavigationEvent.NavigateTo(
        route = TimedTestRequestFixtures.create(
            test = test,
            completion = completion,
        ).toRoute(),
    )

    private fun TestScope.scaffoldState() = MutableGroveScaffoldState(
        coroutinesLauncher = CoroutinesLauncher(scope = backgroundScope),
    )

    private fun eventWith(action: ScheduledTaskAction): Event = EventFixtures.create(
        task = TaskFixtures.create(
            context = TaskContext().apply { this[ScheduledTaskActionKey] = action },
        ),
    )
}
