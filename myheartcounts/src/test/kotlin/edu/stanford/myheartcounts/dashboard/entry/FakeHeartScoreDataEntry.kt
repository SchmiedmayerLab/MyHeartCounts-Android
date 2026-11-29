//
// This source file is part of the My Heart Counts Android open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package edu.stanford.myheartcounts.dashboard.entry

import edu.stanford.myheartcounts.dashboard.HeartScoreComponent

/**
 * A [HeartScoreDataEntry] recording the factors data was added for, answering with the result set
 * through [setAddDataResult] and allowing data for every factor unless [setCanAddData] says otherwise.
 */
class FakeHeartScoreDataEntry : HeartScoreDataEntry {
    private var canAddData = true
    private var addDataResult: Result<Unit> = Result.success(Unit)
    private val mutableAddedComponents = mutableListOf<HeartScoreComponent>()

    /**
     * The factors data was added for, in order.
     */
    val addedComponents: List<HeartScoreComponent> get() = mutableAddedComponents

    /**
     * Sets whether data can be added for any factor.
     */
    fun setCanAddData(canAdd: Boolean) {
        canAddData = canAdd
    }

    /**
     * Sets what adding data answers with.
     */
    fun setAddDataResult(result: Result<Unit>) {
        addDataResult = result
    }

    override fun canAddData(component: HeartScoreComponent): Boolean = canAddData

    override suspend fun addData(component: HeartScoreComponent): Result<Unit> {
        mutableAddedComponents += component
        return addDataResult
    }
}
