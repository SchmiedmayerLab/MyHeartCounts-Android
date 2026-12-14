//
// This source file is part of the My Heart Counts Android open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package edu.stanford.myheartcounts.testenvironment

import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import edu.stanford.myheartcounts.MHCStrings
import edu.stanford.myheartcounts.promptedactions.PromptedActionsFilter
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Launches the app into a participant without demographics, with every prompted action suggested;
 * runs against the Firebase emulator suite.
 */
@RunWith(AndroidJUnit4::class)
class TestEnvironmentPromptedActionsTest {

    @get:Rule(order = 0)
    val composeRule = createEmptyComposeRule()

    @get:Rule(order = 1)
    val environment = TestEnvironmentRule(
        config = TestEnvironmentConfig.enrolledParticipant().let { config ->
            config.copy(
                supplyDemographics = false,
                overrides = config.overrides.copy(promptedActionsFilter = PromptedActionsFilter.None),
            )
        },
    )

    @Test
    fun suggestsCompletingTheStudySetup() {
        // then
        composeRule.waitUntil(timeoutMillis = TIMEOUT_MILLIS) {
            composeRule.onAllNodesWithText(string(id = MHCStrings.prompted_actions_card_title)).fetchSemanticsNodes().isNotEmpty()
        }
    }

    private fun string(id: Int) = InstrumentationRegistry.getInstrumentation().targetContext.getString(id)

    private companion object {
        const val TIMEOUT_MILLIS = 20_000L
    }
}
