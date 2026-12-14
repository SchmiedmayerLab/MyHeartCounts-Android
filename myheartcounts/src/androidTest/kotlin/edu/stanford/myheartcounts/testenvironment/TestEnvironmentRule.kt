//
// This source file is part of the My Heart Counts Android open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package edu.stanford.myheartcounts.testenvironment

import androidx.test.core.app.ActivityScenario
import androidx.test.platform.app.InstrumentationRegistry
import edu.stanford.myheartcounts.MainActivity
import edu.stanford.myheartcounts.firebase.FirebaseTestSession
import edu.stanford.myheartcounts.navigation.Navigator
import kotlinx.coroutines.runBlocking
import org.grovealliance.core.requireDependency
import org.grovealliance.ui.consumeAll
import org.junit.Assume.assumeTrue
import org.junit.rules.TestRule
import org.junit.runner.Description
import org.junit.runners.model.Statement

/**
 * Sets the app up as [config] describes, with any instrumentation arguments applied on top (see
 * [TestEnvironmentArgumentsParser]), then launches [MainActivity] and closes it after the test.
 *
 * Use it with `createEmptyComposeRule()` to drive the launched UI. Tests are skipped unless the build
 * targets the Firebase emulator suite (`-Pmhc.firebaseEmulatorHost`).
 */
class TestEnvironmentRule(
    private val config: TestEnvironmentConfig = TestEnvironmentConfig.enrolledParticipant(),
) : TestRule {

    private var current: ActivityScenario<MainActivity>? = null

    /**
     * The launched activity, while the test runs.
     */
    val scenario: ActivityScenario<MainActivity> get() = requireNotNull(current) { "The app has not been launched." }

    override fun apply(base: Statement, description: Description): Statement = object : Statement() {
        override fun evaluate() {
            assumeTrue("Needs -Pmhc.firebaseEmulatorHost", FirebaseTestSession.isEmulatorConfigured)
            val arguments = InstrumentationRegistry.getArguments()
            val resolved = TestEnvironmentArgumentsParser()
                .parse(
                    arguments = arguments.keySet().associateWith { arguments.getString(it).orEmpty() },
                    base = config,
                )
                .getOrThrow()
            runBlocking { TestEnvironmentSetup().setUp(config = resolved) }
            // Navigation requested while no activity was showing, such as the switch to onboarding
            // when a previous test's participant signed out, belongs to no screen of this test.
            requireDependency<Navigator>().events.consumeAll()
            current = ActivityScenario.launch(MainActivity::class.java)
            try {
                base.evaluate()
            } finally {
                current?.close()
                current = null
            }
        }
    }
}
