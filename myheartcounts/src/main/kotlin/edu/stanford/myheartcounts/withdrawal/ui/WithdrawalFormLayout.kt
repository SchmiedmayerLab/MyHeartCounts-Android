//
// This source file is part of the My Heart Counts Android open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package edu.stanford.myheartcounts.withdrawal.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import org.grovealliance.consent.ConsentForm
import org.grovealliance.consent.ConsentResponses
import org.grovealliance.consent.ConsentScreen
import org.grovealliance.ui.ComposableContent

/**
 * The withdrawal [form] for the participant to sign; [onSigned] receives their answers once they
 * press its button.
 */
data class WithdrawalFormLayout(
    val form: ConsentForm,
    val onSigned: suspend (ConsentResponses) -> Unit,
) : ComposableContent {

    @Composable
    override fun Content(modifier: Modifier) {
        ConsentScreen(
            onConsent = onSigned,
            form = form,
        )
    }
}
