//
// This source file is part of the My Heart Counts Android open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package edu.stanford.myheartcounts.standard.health.exchange

/**
 * The identifier systems and names the app's FHIR records share.
 */
object FhirExchangeIdentifiers {

    /**
     * The root of the deployment's identifier systems and canonicals.
     */
    const val DEPLOYMENT_ROOT = "https://myheartcounts.stanford.edu/fhir"

    /**
     * The system of a participant's identifier, valued by their account id.
     */
    const val PARTICIPANT = "$DEPLOYMENT_ROOT/identifiers/participant"

    /**
     * The system of the identifier of the app writing a record.
     */
    const val WRITER_APPLICATION = "$DEPLOYMENT_ROOT/identifiers/android-application"

    /**
     * The app's name in the records it writes.
     */
    const val APPLICATION_NAME = "My Heart Counts"

    /**
     * The phone's operating system in the records the app writes.
     */
    const val OPERATING_SYSTEM = "Android"
}
