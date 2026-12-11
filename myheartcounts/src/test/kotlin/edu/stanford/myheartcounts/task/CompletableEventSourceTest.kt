//
// This source file is part of the My Heart Counts Android open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package edu.stanford.myheartcounts.task

import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.test.runTest
import org.grovealliance.core.foundation.FakeTimeProvider
import org.grovealliance.scheduler.AllowedCompletionPolicy
import org.grovealliance.scheduler.Event
import org.grovealliance.scheduler.FakeScheduleCalculator
import org.grovealliance.scheduler.FakeScheduler
import org.grovealliance.scheduler.Schedule
import org.grovealliance.scheduler.TaskCategory
import org.grovealliance.scheduler.fixtures.EventFixtures
import org.grovealliance.scheduler.fixtures.OccurrenceFixtures
import org.grovealliance.scheduler.fixtures.OutcomeFixtures
import org.grovealliance.scheduler.fixtures.TaskFixtures
import org.grovealliance.study.StudyTaskCategories
import org.junit.Test
import java.time.Instant
import java.time.ZoneId

class CompletableEventSourceTest {

    private val scheduler = FakeScheduler()
    private val zone: ZoneId = ZoneId.of("UTC")
    private val now: Instant = Instant.parse("2026-01-01T10:00:00Z")
    private val source = CompletableEventSourceImpl(
        scheduler = scheduler,
        scheduleCalculator = FakeScheduleCalculator().apply {
            setZone(zone)
            setNow(now)
        },
        timeProvider = FakeTimeProvider().apply {
            setZone(zone)
            setNow(now)
        },
    )

    @Test
    fun `finds the earliest open electrocardiogram event`() = runTest {
        // given
        val today = eventAt(start = now, id = "today")
        val later = eventAt(start = now.plusSeconds(SECONDS_PER_DAY), id = "later")
        scheduler.setEvents(events = listOf(later, today))

        // when
        val event = source.nextCompletableEvent(task = AlwaysAvailableTask.ELECTROCARDIOGRAM)

        // then
        assertThat(event?.task?.id).isEqualTo("today")
    }

    @Test
    fun `skips completed electrocardiogram events and other tasks`() = runTest {
        // given
        val completed = eventAt(start = now, id = "completed").completed()
        val survey = eventAt(start = now, id = "survey", category = StudyTaskCategories.questionnaire)
        val open = eventAt(start = now.plusSeconds(SECONDS_PER_DAY), id = "open")
        scheduler.setEvents(events = listOf(completed, survey, open))

        // when
        val event = source.nextCompletableEvent(task = AlwaysAvailableTask.ELECTROCARDIOGRAM)

        // then
        assertThat(event?.task?.id).isEqualTo("open")
    }

    @Test
    fun `finds nothing when the only open event may not be completed yet`() = runTest {
        // given
        scheduler.setEvents(
            events = listOf(
                eventAt(
                    start = now.plusSeconds(SECONDS_PER_DAY),
                    id = "tomorrow",
                    completionPolicy = AllowedCompletionPolicy.SAME_DAY,
                ),
            ),
        )

        // when
        val event = source.nextCompletableEvent(task = AlwaysAvailableTask.ELECTROCARDIOGRAM)

        // then
        assertThat(event).isNull()
    }

    @Test
    fun `finds a later event when the earliest open one may not be completed now`() = runTest {
        // given
        val tomorrow = eventAt(
            start = now.plusSeconds(SECONDS_PER_DAY),
            id = "tomorrow",
            completionPolicy = AllowedCompletionPolicy.SAME_DAY,
        )
        val later = eventAt(start = now.plusSeconds(2 * SECONDS_PER_DAY), id = "later")
        scheduler.setEvents(events = listOf(tomorrow, later))

        // when
        val event = source.nextCompletableEvent(task = AlwaysAvailableTask.ELECTROCARDIOGRAM)

        // then
        assertThat(event?.task?.id).isEqualTo("later")
    }

    @Test
    fun `finds an outstanding one-off electrocardiogram event of an earlier day first`() = runTest {
        // given
        val overdue = eventAt(start = now.minusSeconds(3 * SECONDS_PER_DAY), id = "overdue")
        val today = eventAt(start = now, id = "today")
        scheduler.setEvents(events = listOf(today, overdue))

        // when
        val event = source.nextCompletableEvent(task = AlwaysAvailableTask.ELECTROCARDIOGRAM)

        // then
        assertThat(event?.task?.id).isEqualTo("overdue")
    }

    @Test
    fun `skips a missed occurrence of a repeating electrocardiogram`() = runTest {
        // given
        val yesterday = now.minusSeconds(SECONDS_PER_DAY)
        val repeating = FakeScheduleCalculator().apply { setZone(zone) }.daily(
            hour = 10,
            minute = 0,
            startingAt = yesterday,
        )
        val missed = eventAt(start = yesterday, id = "missed", schedule = repeating)
        val today = eventAt(start = now, id = "today")
        scheduler.setEvents(events = listOf(missed, today))

        // when
        val event = source.nextCompletableEvent(task = AlwaysAvailableTask.ELECTROCARDIOGRAM)

        // then
        assertThat(event?.task?.id).isEqualTo("today")
    }

    private fun eventAt(
        start: Instant,
        id: String,
        category: TaskCategory = StudyTaskCategories.customActiveTask(identifier = AlwaysAvailableTask.ECG_IDENTIFIER),
        completionPolicy: AllowedCompletionPolicy = AllowedCompletionPolicy.ANYTIME,
        schedule: Schedule = Schedule.once(at = start),
    ): Event = EventFixtures.create(
        task = TaskFixtures.create(
            id = id,
            category = category,
            schedule = schedule,
            completionPolicy = completionPolicy,
        ),
        occurrence = OccurrenceFixtures.create(start = start, schedule = schedule),
    )

    private fun Event.completed() = copy(
        outcome = OutcomeFixtures.create(
            occurrenceStartDate = occurrence.start,
            completionDate = occurrence.start,
        ),
    )

    private companion object {
        const val SECONDS_PER_DAY = 86_400L
    }
}
