//
// This source file is part of the My Heart Counts Android open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package edu.stanford.myheartcounts.timedtest

import edu.stanford.myheartcounts.task.todayRange
import kotlinx.coroutines.flow.first
import org.grovealliance.core.logging.groveLogger
import org.grovealliance.core.time.TimeProvider
import org.grovealliance.scheduler.Event
import org.grovealliance.scheduler.InstantRange
import org.grovealliance.scheduler.ScheduleCalculator
import org.grovealliance.scheduler.Scheduler
import org.grovealliance.study.ScheduledTaskAction
import org.grovealliance.study.ScheduledTaskActionKey
import org.grovealliance.studydefinition.TimedWalkingTestConfiguration
import java.time.Duration

/**
 * Completes the scheduled tasks that finished timed tests were taken for.
 */
interface TimedTestTaskCompleter {

    /**
     * Completes the task [completion] names for a finished [test], if it is still open and may be
     * completed.
     */
    suspend fun complete(test: TimedWalkingTestConfiguration, completion: TimedTestCompletion)
}

/**
 * Default [TimedTestTaskCompleter] implementation.
 */
class TimedTestTaskCompleterImpl(
    private val scheduler: Scheduler,
    private val scheduleCalculator: ScheduleCalculator,
    private val timeProvider: TimeProvider,
) : TimedTestTaskCompleter {
    private val logger by groveLogger()

    override suspend fun complete(test: TimedWalkingTestConfiguration, completion: TimedTestCompletion) {
        val event = when (completion) {
            is TimedTestCompletion.ScheduledTask -> scheduledEvent(completion = completion)
            TimedTestCompletion.NextMatchingTask -> nextMatchingEvent(test = test)
            TimedTestCompletion.None -> null
        } ?: return
        scheduler.complete(event = event)
            .onFailure { logger.e(it) { "Failed to complete ${event.task.id}" } }
    }

    private suspend fun scheduledEvent(completion: TimedTestCompletion.ScheduledTask): Event? = scheduler
        .queryEvents(
            taskId = completion.taskId,
            range = InstantRange(
                start = completion.occurrenceStart,
                endExclusive = completion.occurrenceStart.plusSeconds(1),
            ),
        )
        .first()
        .firstOrNull { it.occurrence.start == completion.occurrenceStart && !it.isCompleted }

    private suspend fun nextMatchingEvent(test: TimedWalkingTestConfiguration): Event? {
        val startOfToday = timeProvider.todayRange().start
        return scheduler
            .queryEvents(
                range = InstantRange(
                    start = startOfToday,
                    endExclusive = startOfToday.plus(MATCHING_PERIOD),
                ),
            )
            .first()
            .firstOrNull { !it.isCompleted && it.asksFor(test = test) }
            ?.takeIf { scheduleCalculator.isAllowedToComplete(event = it) }
    }

    private fun Event.asksFor(test: TimedWalkingTestConfiguration): Boolean =
        (task.context[ScheduledTaskActionKey] as? ScheduledTaskAction.PromptTimedWalkingTest)?.component?.test == test

    private companion object {
        val MATCHING_PERIOD: Duration = Duration.ofDays(14)
    }
}
