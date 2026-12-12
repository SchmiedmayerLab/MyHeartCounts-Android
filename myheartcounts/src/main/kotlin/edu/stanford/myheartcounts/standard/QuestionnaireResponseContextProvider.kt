//
// This source file is part of the My Heart Counts Android open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package edu.stanford.myheartcounts.standard

import dev.ohs.fhir.model.r4.Identifier
import dev.ohs.fhir.model.r4.Reference
import dev.ohs.fhir.model.r4.Uri
import edu.stanford.myheartcounts.standard.health.exchange.FhirExchangeIdentifiers
import org.grovealliance.account.Account
import org.grovealliance.account.accountId
import org.grovealliance.questionnaire.QuestionnaireConfig
import dev.ohs.fhir.model.r4.String as FhirString

/**
 * Who a participant's questionnaire responses are about.
 */
interface QuestionnaireResponseContextProvider {

    /**
     * The signed-in participant as subject, author and source; empty while nobody is signed in.
     */
    fun responseContext(): QuestionnaireConfig.ResponseContext
}

/**
 * [QuestionnaireResponseContextProvider] naming the participant of [account] by their
 * [FhirExchangeIdentifiers.PARTICIPANT] identifier.
 */
class QuestionnaireResponseContextProviderImpl(
    private val account: Account,
) : QuestionnaireResponseContextProvider {

    override fun responseContext(): QuestionnaireConfig.ResponseContext {
        val accountId = account.details.value?.accountId ?: return QuestionnaireConfig.ResponseContext()
        return QuestionnaireConfig.ResponseContext(
            subject = participant(accountId = accountId),
            author = participant(accountId = accountId),
            source = participant(accountId = accountId),
        )
    }

    private fun participant(accountId: String): Reference = Reference(
        type = Uri(value = PATIENT),
        identifier = Identifier(
            system = Uri(value = FhirExchangeIdentifiers.PARTICIPANT),
            `value` = FhirString(value = accountId),
        ),
    )

    private companion object {
        const val PATIENT = "Patient"
    }
}
