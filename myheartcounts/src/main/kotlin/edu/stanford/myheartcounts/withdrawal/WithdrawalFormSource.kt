//
// This source file is part of the My Heart Counts Android open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package edu.stanford.myheartcounts.withdrawal

import edu.stanford.myheartcounts.study.MHCStudyBundleProvider
import edu.stanford.myheartcounts.study.StudyBundleFiles

/**
 * Finds the form in which participants sign their withdrawal from the study.
 */
interface WithdrawalFormSource {

    /**
     * The withdrawal form's markdown in the consent's locale, or `null` when the study bundle has
     * none and participants withdraw without signing. Fails when the study bundle cannot be read.
     */
    suspend fun withdrawalForm(): Result<String?>
}

/**
 * Default [WithdrawalFormSource] implementation, reading the form from the study bundle.
 */
class WithdrawalFormSourceImpl(
    private val studyBundleProvider: MHCStudyBundleProvider,
) : WithdrawalFormSource {

    override suspend fun withdrawalForm(): Result<String?> =
        studyBundleProvider.resolve(fileRef = StudyBundleFiles.Consent.WITHDRAWAL_FORM)
}
