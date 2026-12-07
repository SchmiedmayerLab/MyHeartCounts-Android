//
// This source file is part of the My Heart Counts Android open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package edu.stanford.myheartcounts.timedtest

import edu.stanford.myheartcounts.featureflag.FeatureFlag
import edu.stanford.myheartcounts.featureflag.FeatureFlags
import edu.stanford.myheartcounts.navigation.NavigationEvent
import edu.stanford.myheartcounts.navigation.Navigator
import org.grovealliance.core.logging.groveLogger
import org.grovealliance.studydefinition.TimedWalkingTestConfiguration

/**
 * Opens timed tests, while they are available.
 */
interface TimedTestLauncher {

    /**
     * Opens the screen of [test], which completes the task of [completion] once finished. Does
     * nothing while timed tests are not available.
     */
    fun launch(test: TimedWalkingTestConfiguration, completion: TimedTestCompletion)
}

/**
 * [TimedTestLauncher] opening the timed test screen while [FeatureFlag.TimedWalkTest] is on.
 */
class TimedTestLauncherImpl(
    private val navigator: Navigator,
    private val featureFlags: FeatureFlags,
) : TimedTestLauncher {
    private val logger by groveLogger()

    override fun launch(test: TimedWalkingTestConfiguration, completion: TimedTestCompletion) {
        if (!featureFlags.isEnabled(flag = FeatureFlag.TimedWalkTest)) {
            logger.w { "Timed tests are not available." }
            return
        }
        navigator.push(
            event = NavigationEvent.NavigateTo(
                route = TimedTestRequest(
                    test = test,
                    completion = completion,
                ).toRoute(),
            ),
        )
    }
}
