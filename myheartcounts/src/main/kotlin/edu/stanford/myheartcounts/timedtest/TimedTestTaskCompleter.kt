//
// This source file is part of the My Heart Counts Android open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package edu.stanford.myheartcounts.timedtest

import edu.stanford.myheartcounts.task.todayRange
import kotlinx.coroutines.flow.first
import org.grovealliance.core.coroutines.runCatchingAsync
import org.grovealliance.core.foundation.TimeProvider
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
     * The task occurrence [completion] stands for once [test] finished: the one it was started from,
     * or the next open one asking for [test] that may be completed. `null` when there is none.
     */
    suspend fun resolve(
        test: TimedWalkingTestConfiguration,
        completion: TimedTestCompletion,
    ): TimedTestCompletion.ScheduledTask?

    /**
     * Completes the occurrence [task] names, if it is still open. Completing it again does nothing.
     */
    suspend fun complete(task: TimedTestCompletion.ScheduledTask): Result<Unit>
}

/**
 * Default [TimedTestTaskCompleter] implementation.
 */
class TimedTestTaskCompleterImpl(
    private val scheduler: Scheduler,
    private val scheduleCalculator: ScheduleCalculator,
    private val timeProvider: TimeProvider,
) : TimedTestTaskCompleter {
    override suspend fun resolve(
        test: TimedWalkingTestConfiguration,
        completion: TimedTestCompletion,
    ): TimedTestCompletion.ScheduledTask? = when (completion) {
        is TimedTestCompletion.ScheduledTask -> completion
        TimedTestCompletion.NextMatchingTask -> nextMatchingEvent(test = test)?.let {
            TimedTestCompletion.ScheduledTask(
                taskId = it.task.id,
                occurrenceStart = it.occurrence.start,
            )
        }
        TimedTestCompletion.None -> null
    }

    override suspend fun complete(task: TimedTestCompletion.ScheduledTask): Result<Unit> = runCatchingAsync {
        val event = scheduledEvent(task = task) ?: return@runCatchingAsync
        scheduler.complete(event = event).getOrThrow()
    }

    private suspend fun scheduledEvent(task: TimedTestCompletion.ScheduledTask): Event? = scheduler
        .queryEvents(
            taskId = task.taskId,
            range = InstantRange(
                start = task.occurrenceStart,
                endExclusive = task.occurrenceStart.plusSeconds(1),
            ),
        )
        .first()
        .firstOrNull { it.occurrence.start == task.occurrenceStart && !it.isCompleted }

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
