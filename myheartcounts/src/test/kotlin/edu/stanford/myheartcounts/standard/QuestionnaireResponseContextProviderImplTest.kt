//
// This source file is part of the My Heart Counts Android open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package edu.stanford.myheartcounts.standard

import com.google.common.truth.Truth.assertThat
import org.grovealliance.account.AccountDetails
import org.grovealliance.account.AccountKeys
import org.grovealliance.account.FakeAccount
import org.junit.Test

class QuestionnaireResponseContextProviderImplTest {
    private val account = FakeAccount()
    private val provider = QuestionnaireResponseContextProviderImpl(account = account)

    @Test
    fun `the signed-in participant is the subject, author and source of their responses`() {
        // given
        account.supplyUserDetails(
            details = AccountDetails().apply {
                this[AccountKeys.accountId::class] = "account-id"
            },
        )

        // when
        val context = provider.responseContext()

        // then
        val references = listOf(context.subject, context.author, context.source)
        assertThat(references.map { it?.type?.value }).containsExactly("Patient", "Patient", "Patient")
        assertThat(references.map { it?.identifier?.system?.value }.distinct())
            .containsExactly("https://myheartcounts.stanford.edu/fhir/identifiers/participant")
        assertThat(references.map { it?.identifier?.value?.value }.distinct()).containsExactly("account-id")
        assertThat(references.map { it?.reference?.value }.distinct()).containsExactly(null)
    }

    @Test
    fun `without a signed-in participant the context is empty`() {
        // when
        val context = provider.responseContext()

        // then
        assertThat(listOf(context.subject, context.author, context.source)).containsExactly(null, null, null)
    }
}
