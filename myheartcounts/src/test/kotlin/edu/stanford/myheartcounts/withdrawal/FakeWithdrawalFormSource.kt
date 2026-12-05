//
// This source file is part of the My Heart Counts Android open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package edu.stanford.myheartcounts.withdrawal

/**
 * A [WithdrawalFormSource] answering with a configured result, no form until told otherwise.
 */
class FakeWithdrawalFormSource : WithdrawalFormSource {
    private var result: Result<String?> = Result.success(null)

    /**
     * Sets what [withdrawalForm] returns.
     */
    fun setWithdrawalForm(result: Result<String?>) {
        this.result = result
    }

    override suspend fun withdrawalForm(): Result<String?> = result
}
