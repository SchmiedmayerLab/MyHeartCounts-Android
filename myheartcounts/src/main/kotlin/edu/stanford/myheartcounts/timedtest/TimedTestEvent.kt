//
// This source file is part of the My Heart Counts Android open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package edu.stanford.myheartcounts.timedtest

/**
 * Something the timed test screen has to do once.
 */
sealed interface TimedTestEvent {

    /**
     * Ask the participant to grant [permission].
     */
    data class RequestPermission(val permission: String) : TimedTestEvent

    /**
     * Ask the participant to grant [permissions] together, which let the test measure its distance
     * more precisely.
     */
    data class RequestDistancePermissions(val permissions: List<String>) : TimedTestEvent
}
