//
// This source file is part of the My Heart Counts Android open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package edu.stanford.myheartcounts.dashboard.pastdata

import edu.stanford.myheartcounts.task.AlwaysAvailableTask
import java.util.UUID

/**
 * An intent raised by the past timed test results screen.
 */
sealed interface PastTimedWalkTestResultsAction {

    /**
     * The participant left the screen.
     */
    data object Close : PastTimedWalkTestResultsAction

    /**
     * The participant went back from an open result to the list of results.
     */
    data object Back : PastTimedWalkTestResultsAction

    /**
     * The participant asked to read the results again after they couldn't be read.
     */
    data object Retry : PastTimedWalkTestResultsAction

    /**
     * The participant chose to take [task]'s test.
     */
    data class TestSelected(val task: AlwaysAvailableTask) : PastTimedWalkTestResultsAction

    /**
     * The participant opened the result identified by [id].
     */
    data class ResultSelected(val id: UUID) : PastTimedWalkTestResultsAction
}
