//
// This source file is part of the My Heart Counts Android open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package edu.stanford.myheartcounts.promptedactions

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class PromptedActionsFilterTest {

    private val demographics = PromptedActionFixtures.create(type = PromptedActionType.CompleteDemographics)
    private val verifyEmail = PromptedActionFixtures.create(type = PromptedActionType.VerifyAccountEmail)
    private val actions = listOf(demographics, verifyEmail)

    @Test
    fun `none lets every action through`() {
        // when
        val filtered = PromptedActionsFilter.None.apply(actions = actions)

        // then
        assertThat(filtered).containsExactly(demographics, verifyEmail).inOrder()
    }

    @Test
    fun `only lets through the listed actions`() {
        // when
        val filtered = PromptedActionsFilter.Only(ids = setOf("email-verification")).apply(actions = actions)

        // then
        assertThat(filtered).containsExactly(verifyEmail)
    }

    @Test
    fun `only without ids lets no action through`() {
        // when
        val filtered = PromptedActionsFilter.Only(ids = emptySet()).apply(actions = actions)

        // then
        assertThat(filtered).isEmpty()
    }

    @Test
    fun `except keeps out the listed actions`() {
        // when
        val filtered = PromptedActionsFilter.Except(ids = setOf("email-verification")).apply(actions = actions)

        // then
        assertThat(filtered).containsExactly(demographics)
    }
}
