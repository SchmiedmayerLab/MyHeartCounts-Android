//
// This source file is part of the My Heart Counts Android open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package edu.stanford.myheartcounts.task

import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.grovealliance.core.foundation.FakeTimeProvider
import org.grovealliance.scheduler.Event
import org.grovealliance.scheduler.FakeScheduleCalculator
import org.grovealliance.scheduler.FakeScheduler
import org.grovealliance.scheduler.Schedule
import org.grovealliance.scheduler.fixtures.EventFixtures
import org.grovealliance.scheduler.fixtures.OccurrenceFixtures
import org.grovealliance.scheduler.fixtures.TaskFixtures
import org.grovealliance.study.StudyTaskCategories
import org.junit.Test
import java.time.Instant
import java.time.ZoneId

class ElectrocardiogramEventCompleterTest {

    private val scheduler = FakeScheduler()
    private val zone: ZoneId = ZoneId.of("UTC")
    private val now: Instant = Instant.parse("2026-01-01T10:00:00Z")
    private val timeProvider = FakeTimeProvider().apply {
        setZone(zone)
        setNow(now)
    }

    @Test
    fun `completes the scheduled event it was asked to complete`() = runTest {
        // given
        val event = eventAt(start = now, id = "today")
        scheduler.setEvents(events = listOf(event))

        // when
        completer().complete(request = request(event = event, completesEvent = true))
        advanceUntilIdle()

        // then
        assertThat(scheduler.outcomes.map { it.taskId }).containsExactly("today")
    }

    @Test
    fun `completes no event when asked not to`() = runTest {
        // given
        val event = eventAt(start = now, id = "today")
        scheduler.setEvents(events = listOf(event))

        // when
        completer().complete(request = request(event = event, completesEvent = false))
        advanceUntilIdle()

        // then
        assertThat(scheduler.outcomes).isEmpty()
    }

    @Test
    fun `completes no event when the scheduled one is gone`() = runTest {
        // given
        val event = eventAt(start = now, id = "today")

        // when
        completer().complete(request = request(event = event, completesEvent = true))
        advanceUntilIdle()

        // then
        assertThat(scheduler.outcomes).isEmpty()
    }

    @Test
    fun `completes the next open event for the always-available electrocardiogram`() = runTest {
        // given
        scheduler.setEvents(events = listOf(eventAt(start = now.plusSeconds(SECONDS_PER_DAY), id = "tomorrow")))

        // when
        completer().complete(request = ElectrocardiogramRequest.AlwaysAvailable)
        advanceUntilIdle()

        // then
        assertThat(scheduler.outcomes.map { it.taskId }).containsExactly("tomorrow")
    }

    private fun TestScope.completer() = ElectrocardiogramEventCompleterImpl(
        scheduler = scheduler,
        completableEventSource = CompletableEventSourceImpl(
            scheduler = scheduler,
            scheduleCalculator = FakeScheduleCalculator().apply {
                setZone(zone)
                setNow(now)
            },
            timeProvider = timeProvider,
        ),
        timeProvider = timeProvider,
        scope = this,
    )

    private fun request(event: Event, completesEvent: Boolean) = ElectrocardiogramRequest.ScheduledEvent(
        taskId = event.task.id,
        occurrenceStartMillis = event.occurrence.start.toEpochMilli(),
        completesEvent = completesEvent,
    )

    private fun eventAt(start: Instant, id: String): Event {
        val schedule = Schedule.once(at = start)
        return EventFixtures.create(
            task = TaskFixtures.create(
                id = id,
                category = StudyTaskCategories.customActiveTask(identifier = AlwaysAvailableTask.ECG_IDENTIFIER),
                schedule = schedule,
            ),
            occurrence = OccurrenceFixtures.create(start = start, schedule = schedule),
        )
    }

    private companion object {
        const val SECONDS_PER_DAY = 86_400L
    }
}
