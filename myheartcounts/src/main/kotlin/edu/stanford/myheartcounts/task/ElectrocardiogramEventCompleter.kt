//
// This source file is part of the My Heart Counts Android open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package edu.stanford.myheartcounts.task

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import org.grovealliance.core.foundation.TimeProvider
import org.grovealliance.core.logging.groveLogger
import org.grovealliance.scheduler.Event
import org.grovealliance.scheduler.InstantRange
import org.grovealliance.scheduler.Scheduler
import java.time.Instant

/**
 * Settles an electrocardiogram the participant marked as complete.
 */
interface ElectrocardiogramEventCompleter {

    /**
     * Completes the event [request] settles, if any. Returns at once; the work continues after the
     * electrocardiogram is closed.
     */
    fun complete(request: ElectrocardiogramRequest)
}

/**
 * Default [ElectrocardiogramEventCompleter] implementation, working in [scope], which outlives the
 * electrocardiogram screen.
 */
class ElectrocardiogramEventCompleterImpl(
    private val scheduler: Scheduler,
    private val completableEventSource: CompletableEventSource,
    private val timeProvider: TimeProvider,
    private val scope: CoroutineScope,
) : ElectrocardiogramEventCompleter {
    private val logger by groveLogger()

    override fun complete(request: ElectrocardiogramRequest) {
        scope.launch {
            val event = when (request) {
                is ElectrocardiogramRequest.ScheduledEvent -> if (request.completesEvent) event(request = request) else null
                ElectrocardiogramRequest.AlwaysAvailable ->
                    completableEventSource.nextCompletableEvent(task = AlwaysAvailableTask.ELECTROCARDIOGRAM)
            } ?: return@launch
            scheduler.complete(event = event)
                .onFailure { logger.e(it) { "Failed to complete ${event.task.id}" } }
        }
    }

    private suspend fun event(request: ElectrocardiogramRequest.ScheduledEvent): Event? {
        val start = Instant.ofEpochMilli(request.occurrenceStartMillis)
        val id = Event.Id(taskId = request.taskId, occurrenceStart = start)
        val events = scheduler.queryEvents(
            taskId = request.taskId,
            range = InstantRange(
                start = start,
                endExclusive = maxOf(start, timeProvider.nowInstant()).plusMillis(1),
            ),
        ).first()
        return events.firstOrNull { it.id == id }
            ?: null.also { logger.w { "No event $id is scheduled." } }
    }
}
