//
// This source file is part of the My Heart Counts Android open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package edu.stanford.myheartcounts.standard.consent

import org.grovealliance.consent.ConsentResponses

/**
 * A [MHCConsentHandler] that records the consent responses and withdrawal forms it is asked to
 * upload and answers with configured results, success until set otherwise. Shares succeed without
 * effect.
 */
class FakeMHCConsentHandler : MHCConsentHandler {
    private var withdrawalFormResult: Result<Unit> = Result.success(Unit)
    private var uploadResult: Result<Unit> = Result.success(Unit)
    private val _uploads = mutableListOf<ConsentResponses>()
    private val _withdrawalForms = mutableListOf<String>()

    /**
     * The markdown of every withdrawal form uploaded, in call order.
     */
    val withdrawalForms: List<String> get() = _withdrawalForms

    /**
     * The responses of every consent upload, in call order.
     */
    val uploads: List<ConsentResponses> get() = _uploads

    /**
     * Sets what [upload] returns.
     */
    fun setUploadResult(result: Result<Unit>) {
        uploadResult = result
    }

    /**
     * Sets what [uploadWithdrawalForm] returns.
     */
    fun setWithdrawalFormResult(result: Result<Unit>) {
        withdrawalFormResult = result
    }

    override suspend fun upload(responses: ConsentResponses): Result<Unit> {
        _uploads.add(responses)
        return uploadResult
    }

    override suspend fun share(responses: ConsentResponses): Result<Unit> = Result.success(Unit)

    override suspend fun uploadWithdrawalForm(markdown: String, responses: ConsentResponses): Result<Unit> {
        _withdrawalForms.add(markdown)
        return withdrawalFormResult
    }
}
