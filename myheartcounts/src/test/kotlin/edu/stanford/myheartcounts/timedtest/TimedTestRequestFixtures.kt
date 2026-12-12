//
// This source file is part of the My Heart Counts Android open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package edu.stanford.myheartcounts.timedtest

import org.grovealliance.studydefinition.TimedWalkingTestConfiguration

/**
 * Requests to take a timed test, for tests.
 */
object TimedTestRequestFixtures {

    /**
     * A [TimedTestRequest] with the given properties.
     */
    fun create(
        test: TimedWalkingTestConfiguration = TimedTestResultFixtures.sixMinuteWalk,
        completion: TimedTestCompletion = TimedTestCompletion.NextMatchingTask,
    ): TimedTestRequest = TimedTestRequest(
        test = test,
        completion = completion,
    )
}
