//
// This source file is part of the My Heart Counts Android open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package edu.stanford.myheartcounts.timedtest

import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.test.runTest
import org.grovealliance.core.foundation.FakeTimeProvider
import org.grovealliance.scheduler.Event
import org.grovealliance.scheduler.FakeScheduleCalculator
import org.grovealliance.scheduler.FakeScheduler
import org.grovealliance.scheduler.TaskContext
import org.grovealliance.scheduler.fixtures.EventFixtures
import org.grovealliance.scheduler.fixtures.OccurrenceFixtures
import org.grovealliance.scheduler.fixtures.OutcomeFixtures
import org.grovealliance.scheduler.fixtures.TaskFixtures
import org.grovealliance.study.ScheduledTaskActionKey
import org.grovealliance.study.fixtures.ScheduledTaskActionFixtures
import org.grovealliance.studydefinition.TimedWalkingTestConfiguration
import org.grovealliance.studydefinition.fixtures.ComponentFixtures
import org.junit.Test
import java.time.Instant
import java.time.ZoneId

class TimedTestTaskCompleterTest {

    private val zone = ZoneId.of("UTC")
    private val now = Instant.parse("2026-01-01T10:00:00Z")
    private val scheduler = FakeScheduler()
    private val completer = TimedTestTaskCompleterImpl(
        scheduler = scheduler,
        scheduleCalculator = FakeScheduleCalculator().apply {
            setZone(zone = zone)
            setNow(instant = now)
        },
        timeProvider = FakeTimeProvider().apply {
            setZone(zone = zone)
            setNow(instant = now)
        },
    )

    @Test
    fun `completes the next open task asking for the same test`() = runTest {
        // given
        scheduler.setEvents(
            events = listOf(
                event(id = "run", start = now, test = TimedTestResultFixtures.twelveMinuteRun),
                event(id = "done", start = now, isCompleted = true),
                event(id = "next", start = now.plusSeconds(DAY)),
                event(id = "later", start = now.plusSeconds(2 * DAY)),
            ),
        )

        // when
        complete(completion = TimedTestCompletion.NextMatchingTask)

        // then
        assertThat(scheduler.outcomes.map { it.taskId }).containsExactly("next")
    }

    @Test
    fun `leaves tasks more than two weeks away and earlier ones open`() = runTest {
        // given
        scheduler.setEvents(
            events = listOf(
                event(id = "yesterday", start = now.minusSeconds(DAY)),
                event(id = "far", start = now.plusSeconds(15 * DAY)),
            ),
        )

        // when
        complete(completion = TimedTestCompletion.NextMatchingTask)

        // then
        assertThat(scheduler.outcomes).isEmpty()
    }

    @Test
    fun `completes the task the test was started from, also when it was missed`() = runTest {
        // given
        val missed = now.minusSeconds(5 * DAY)
        scheduler.setEvents(
            events = listOf(
                event(id = "missed", start = missed),
                event(id = "next", start = now.plusSeconds(DAY)),
            ),
        )

        // when
        complete(completion = TimedTestCompletion.ScheduledTask(taskId = "missed", occurrenceStart = missed))

        // then
        assertThat(scheduler.outcomes.map { it.taskId }).containsExactly("missed")
    }

    @Test
    fun `completing an occurrence again does nothing`() = runTest {
        // given
        scheduler.setEvents(
            events = listOf(
                event(
                    id = "done",
                    start = now,
                    isCompleted = true,
                ),
            ),
        )

        // when
        val result = completer.complete(
            task = TimedTestCompletion.ScheduledTask(
                taskId = "done",
                occurrenceStart = now,
            ),
        )

        // then
        assertThat(result.isSuccess).isTrue()
        assertThat(scheduler.outcomes).isEmpty()
    }

    @Test
    fun `completes nothing when the test completes nothing`() = runTest {
        // given
        scheduler.setEvents(events = listOf(event(id = "next", start = now)))

        // when
        complete(completion = TimedTestCompletion.None)

        // then
        assertThat(scheduler.outcomes).isEmpty()
    }

    private suspend fun complete(completion: TimedTestCompletion) {
        completer.resolve(
            test = TimedTestResultFixtures.sixMinuteWalk,
            completion = completion,
        )?.let { completer.complete(task = it) }
    }

    private fun event(
        id: String,
        start: Instant,
        test: TimedWalkingTestConfiguration = TimedTestResultFixtures.sixMinuteWalk,
        isCompleted: Boolean = false,
    ): Event = EventFixtures.create(
        task = TaskFixtures.create(
            id = id,
            context = TaskContext().apply {
                this[ScheduledTaskActionKey] = ScheduledTaskActionFixtures.createPromptTimedWalkingTest(
                    component = ComponentFixtures.createTimedWalkingTest(test = test),
                )
            },
        ),
        occurrence = OccurrenceFixtures.create(start = start),
        outcome = if (isCompleted) OutcomeFixtures.create(taskId = id) else null,
    )

    private companion object {
        const val DAY = 86_400L
    }
}
