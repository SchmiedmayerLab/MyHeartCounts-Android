//
// This source file is part of the My Heart Counts Android open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package edu.stanford.myheartcounts.task

import kotlinx.serialization.Serializable

/**
 * An electrocardiogram the participant is asked to record, and what marking it as complete settles.
 */
@Serializable
sealed interface ElectrocardiogramRequest {

    /**
     * The electrocardiogram of the scheduled event of task [taskId] starting at
     * [occurrenceStartMillis], which is completed when [completesEvent] is set.
     */
    @Serializable
    data class ScheduledEvent(
        val taskId: String,
        val occurrenceStartMillis: Long,
        val completesEvent: Boolean,
    ) : ElectrocardiogramRequest

    /**
     * The always-available electrocardiogram, which completes the event [CompletableEventSource]
     * finds for it.
     */
    @Serializable
    data object AlwaysAvailable : ElectrocardiogramRequest
}
