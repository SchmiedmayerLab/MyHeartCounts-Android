//
// This source file is part of the My Heart Counts Android open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package edu.stanford.myheartcounts.task

/**
 * An [ElectrocardiogramEventCompleter] that records the requests it is asked to settle.
 */
class FakeElectrocardiogramEventCompleter : ElectrocardiogramEventCompleter {

    /**
     * The requests [complete] was called with, in order.
     */
    val completedRequests = mutableListOf<ElectrocardiogramRequest>()

    override fun complete(request: ElectrocardiogramRequest) {
        completedRequests.add(request)
    }
}
