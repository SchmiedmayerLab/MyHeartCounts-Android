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
}
