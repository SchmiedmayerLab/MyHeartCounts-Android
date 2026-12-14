//
// This source file is part of the My Heart Counts Android open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package edu.stanford.myheartcounts.testenvironment

import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.lifecycle.Lifecycle
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.google.common.truth.Truth.assertThat
import edu.stanford.myheartcounts.MHCStrings
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Launches the app into a participant set up by [TestEnvironmentRule]; runs against the Firebase
 * emulator suite.
 */
@RunWith(AndroidJUnit4::class)
class TestEnvironmentLaunchTest {

    @get:Rule(order = 0)
    val composeRule = createEmptyComposeRule()

    @get:Rule(order = 1)
    val environment = TestEnvironmentRule()

    @Test
    fun startsInTheStudyOfAnEnrolledParticipant() {
        // then
        assertThat(environment.scenario.state).isEqualTo(Lifecycle.State.RESUMED)
        composeRule.waitUntil(timeoutMillis = TIMEOUT_MILLIS) {
            composeRule.onAllNodesWithText(string(id = MHCStrings.home_tab_upcoming)).fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText(string(id = MHCStrings.prompted_actions_card_title)).assertDoesNotExist()
    }

    private fun string(id: Int) = InstrumentationRegistry.getInstrumentation().targetContext.getString(id)

    private companion object {
        const val TIMEOUT_MILLIS = 20_000L
    }
}
