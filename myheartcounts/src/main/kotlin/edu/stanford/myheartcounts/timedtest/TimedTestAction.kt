//
// This source file is part of the My Heart Counts Android open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package edu.stanford.myheartcounts.timedtest

import org.grovealliance.ui.PermissionResult

/**
 * An intent raised by the timed test screen.
 */
sealed interface TimedTestAction {

    /**
     * The participant closed the screen.
     */
    data object Close : TimedTestAction

    /**
     * The participant started the test.
     */
    data object StartSelected : TimedTestAction

    /**
     * The participant cancelled the test in progress.
     */
    data object CancelSelected : TimedTestAction

    /**
     * The participant answered the permission request with [result].
     */
    data class PermissionChanged(val result: PermissionResult) : TimedTestAction

    /**
     * The participant answered the request for the permissions that let the test measure its
     * distance more precisely, whichever way.
     */
    data object DistancePermissionsAnswered : TimedTestAction

    /**
     * The participant asked to change the app's permissions.
     */
    data object SettingsSelected : TimedTestAction

    /**
     * The participant asked to enter their height.
     */
    data object DemographicsSelected : TimedTestAction

    /**
     * The participant asked for the reference ranges at [url].
     */
    data class ReferenceSelected(val url: String) : TimedTestAction
}
