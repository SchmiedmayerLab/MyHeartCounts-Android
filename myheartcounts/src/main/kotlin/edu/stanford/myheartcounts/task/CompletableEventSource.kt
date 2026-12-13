//
// This source file is part of the My Heart Counts Android open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package edu.stanford.myheartcounts.task

import kotlinx.coroutines.flow.first
import org.grovealliance.core.foundation.TimeProvider
import org.grovealliance.scheduler.Event
import org.grovealliance.scheduler.InstantRange
import org.grovealliance.scheduler.ScheduleCalculator
import org.grovealliance.scheduler.Scheduler

/**
 * Finds the scheduled event that performing an always-available task completes.
 */
interface CompletableEventSource {
    /**
     * The earliest open event that asks for [task] and whose completion policy allows completing it
     * now, or `null` when there is none. Considered are the events of the next two weeks, today
     * included, and one-off events of the two weeks before today that are still outstanding; a
     * missed occurrence of a repeating task is not.
     */
    suspend fun nextCompletableEvent(task: AlwaysAvailableTask): Event?
}

/**
 * Reads the events from [scheduler], judging their completion policy with [scheduleCalculator].
 */
class CompletableEventSourceImpl(
    private val scheduler: Scheduler,
    private val scheduleCalculator: ScheduleCalculator,
    private val timeProvider: TimeProvider,
) : CompletableEventSource {

    override suspend fun nextCompletableEvent(task: AlwaysAvailableTask): Event? {
        val today = timeProvider.todayRange()
        val startOfToday = today.start.atZone(timeProvider.currentZone())
        val range = InstantRange(
            start = startOfToday.minusDays(EVENT_DAYS).toInstant(),
            endExclusive = startOfToday.plusDays(EVENT_DAYS).toInstant(),
        )
        return scheduler.queryEvents(range = range)
            .first()
            .filter { event ->
                !event.isCompleted &&
                    task.isRequestedBy(event = event) &&
                    (event.occurrence.start >= today.start || event.occurrence.schedule.recurrence == null) &&
                    scheduleCalculator.isAllowedToComplete(event)
            }
            .minByOrNull { it.occurrence.start }
    }

    private companion object {
        /**
         * How many days before and after the start of today events are considered.
         */
        const val EVENT_DAYS = 14L
    }
}
