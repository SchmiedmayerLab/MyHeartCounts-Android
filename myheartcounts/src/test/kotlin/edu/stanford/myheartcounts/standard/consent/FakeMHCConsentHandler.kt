//
// This source file is part of the My Heart Counts Android open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package edu.stanford.myheartcounts.standard.consent

import org.grovealliance.consent.ConsentResponses

/**
 * A [MHCConsentHandler] that records the withdrawal forms it is asked to upload and answers with a
 * configured result. Consent uploads and shares succeed without effect.
 */
class FakeMHCConsentHandler : MHCConsentHandler {
    private var withdrawalFormResult: Result<Unit> = Result.success(Unit)
    private val _withdrawalForms = mutableListOf<String>()

    /**
     * The markdown of every withdrawal form uploaded, in call order.
     */
    val withdrawalForms: List<String> get() = _withdrawalForms

    /**
     * Sets what [uploadWithdrawalForm] returns.
     */
    fun setWithdrawalFormResult(result: Result<Unit>) {
        withdrawalFormResult = result
    }

    override suspend fun upload(responses: ConsentResponses): Result<Unit> = Result.success(Unit)

    override suspend fun share(responses: ConsentResponses): Result<Unit> = Result.success(Unit)

    override suspend fun uploadWithdrawalForm(markdown: String, responses: ConsentResponses): Result<Unit> {
        _withdrawalForms.add(markdown)
        return withdrawalFormResult
    }
}
