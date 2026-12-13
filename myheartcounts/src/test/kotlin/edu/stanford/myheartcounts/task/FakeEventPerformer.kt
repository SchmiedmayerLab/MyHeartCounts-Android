//
// This source file is part of the My Heart Counts Android open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package edu.stanford.myheartcounts.task

import org.grovealliance.scheduler.Event
import org.grovealliance.ui.MutableGroveScaffoldState

/**
 * An [EventPerformer] that records every request instead of performing it.
 */
class FakeEventPerformer : EventPerformer {
    private val _requests = mutableListOf<Request>()
    private val _alwaysAvailableTasks = mutableListOf<AlwaysAvailableTask>()

    /**
     * Every request passed to [perform], in order.
     */
    val requests: List<Request> get() = _requests

    /**
     * Every task passed to [performAlwaysAvailable], in order.
     */
    val alwaysAvailableTasks: List<AlwaysAvailableTask> get() = _alwaysAvailableTasks

    override suspend fun perform(
        event: Event,
        completesEvent: Boolean,
        scaffoldState: MutableGroveScaffoldState,
    ) {
        _requests += Request(
            event = event,
            completesEvent = completesEvent,
        )
    }

    override fun performAlwaysAvailable(task: AlwaysAvailableTask) {
        _alwaysAvailableTasks += task
    }

    /**
     * A recorded call of [perform].
     */
    data class Request(
        val event: Event,
        val completesEvent: Boolean,
    )
}
