//
// This source file is part of the My Heart Counts Android open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package edu.stanford.myheartcounts.notification

/**
 * A [PermissionChecker] that grants every permission until [setGranted] says otherwise.
 */
class FakePermissionChecker : PermissionChecker {
    private val denied = mutableSetOf<String>()

    /**
     * Sets whether [permission] is granted.
     */
    fun setGranted(permission: String, isGranted: Boolean) {
        if (isGranted) denied -= permission else denied += permission
    }

    override fun isPermissionGranted(permission: String): Boolean = permission !in denied
}
