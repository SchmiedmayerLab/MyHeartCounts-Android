//
// This source file is part of the My Heart Counts Android open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package edu.stanford.myheartcounts.timedtest

import edu.stanford.myheartcounts.navigation.MHCRoute
import kotlinx.serialization.Serializable
import org.grovealliance.foundation.JsonSerializer
import org.grovealliance.studydefinition.TimedWalkingTestConfiguration

/**
 * A request to take [test] on the timed test screen, completing the task of [completion].
 */
@Serializable
data class TimedTestRequest(
    val test: TimedWalkingTestConfiguration,
    val completion: TimedTestCompletion,
) {
    /**
     * The route of the timed test screen for this request.
     */
    fun toRoute() = MHCRoute.TimedTest(
        request = JsonSerializer.encode(value = this, strategy = serializer()),
    )
}
