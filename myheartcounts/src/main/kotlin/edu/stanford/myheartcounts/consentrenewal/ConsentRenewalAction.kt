//
// This source file is part of the My Heart Counts Android open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package edu.stanford.myheartcounts.consentrenewal

import org.grovealliance.consent.ConsentFormState

/**
 * A user interaction within the consent renewal flow for the view model to act on.
 */
sealed interface ConsentRenewalAction {

    /**
     * The participant continued to the next page.
     */
    data object Continue : ConsentRenewalAction

    /**
     * The participant went back, to the previous page where there is one.
     */
    data object Back : ConsentRenewalAction

    /**
     * The participant changed a response in the consent form, which is now in [state].
     */
    data class ConsentFormChanged(val state: ConsentFormState) : ConsentRenewalAction

    /**
     * The participant asked to share the filled-in consent form.
     */
    data object Share : ConsentRenewalAction
}
