//
// This source file is part of the My Heart Counts Android open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package edu.stanford.myheartcounts.timedtest

import java.time.Instant

/**
 * Step counter readings for tests.
 */
object StepReadingFixtures {

    /**
     * A [StepReading] with the given properties.
     */
    fun create(
        total: Long = 0,
        measuredAt: Instant = Instant.parse("2026-01-01T09:00:00Z"),
    ): StepReading = StepReading(
        total = total,
        measuredAt = measuredAt,
    )
}
