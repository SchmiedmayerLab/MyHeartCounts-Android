//
// This source file is part of the My Heart Counts Android open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package edu.stanford.myheartcounts.ui.consent

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import org.grovealliance.consent.ConsentFormState
import org.grovealliance.consent.ConsentResponses
import org.grovealliance.consent.ConsentScreen
import org.grovealliance.ui.ComposableContent

/**
 * The study's consent document for the participant to sign. [onConsent] receives the collected
 * [ConsentResponses] once the document is fully signed; [onFormChanged] receives the form's state
 * whenever a response or its completion changes.
 *
 * The form takes each signature once: to let the participant sign again, show a new layout with a
 * new [onConsent].
 */
data class ConsentLayout(
    val onConsent: suspend (ConsentResponses) -> Unit,
    val onFormChanged: (ConsentFormState) -> Unit,
) : ComposableContent {
    @Composable
    override fun Content(modifier: Modifier) {
        ConsentScreen(
            onConsent = onConsent,
            onFormChanged = onFormChanged,
        )
    }
}
