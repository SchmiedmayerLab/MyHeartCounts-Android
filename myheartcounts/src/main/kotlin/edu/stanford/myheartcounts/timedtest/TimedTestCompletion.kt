//
// This source file is part of the My Heart Counts Android open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package edu.stanford.myheartcounts.timedtest

import kotlinx.serialization.Serializable
import org.grovealliance.foundation.InstantSerializer
import java.time.Instant

/**
 * The scheduled task a timed test completes.
 */
@Serializable
sealed interface TimedTestCompletion {

    /**
     * The test completes the task occurrence it was started from.
     */
    @Serializable
    data class ScheduledTask(
        val taskId: String,
        @Serializable(with = InstantSerializer::class)
        val occurrenceStart: Instant,
    ) : TimedTestCompletion

    /**
     * The test was not started from a task; it completes the next open one asking for the same test.
     */
    @Serializable
    data object NextMatchingTask : TimedTestCompletion

    /**
     * The test completes nothing.
     */
    @Serializable
    data object None : TimedTestCompletion
}
