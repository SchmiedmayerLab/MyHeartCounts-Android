//
// This source file is part of the My Heart Counts Android open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package edu.stanford.myheartcounts.timedtest

/**
 * What keeps a timed test from starting.
 */
enum class TimedTestProblem {
    MissingPermission,
    MissingHeight,
    NoStepCounter,
}
