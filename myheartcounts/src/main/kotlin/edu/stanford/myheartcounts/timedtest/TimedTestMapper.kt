//
// This source file is part of the My Heart Counts Android open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package edu.stanford.myheartcounts.timedtest

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.DirectionsRun
import androidx.compose.material.icons.automirrored.filled.DirectionsWalk
import edu.stanford.myheartcounts.MHCStrings
import edu.stanford.myheartcounts.timedtest.ui.TimedTestCountdown
import edu.stanford.myheartcounts.timedtest.ui.TimedTestHeader
import edu.stanford.myheartcounts.ui.AppBarTextAction
import edu.stanford.myheartcounts.ui.ExternalLink
import edu.stanford.myheartcounts.ui.TextRow
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn
import org.grovealliance.core.foundation.TimeProvider
import org.grovealliance.studydefinition.TimedWalkingTestConfiguration
import org.grovealliance.ui.ActionSink
import org.grovealliance.ui.AsyncTextButton
import org.grovealliance.ui.GroveAppBar
import org.grovealliance.ui.GroveSectionList
import org.grovealliance.ui.GroveSectionListBuilderScope
import org.grovealliance.ui.ImageResource
import org.grovealliance.ui.StringResource
import org.grovealliance.ui.groveAppBar
import org.grovealliance.ui.groveSectionList
import org.grovealliance.ui.theme.Spacings
import java.time.Duration
import java.time.Instant
import kotlin.time.Duration.Companion.seconds

/**
 * Builds the timed test screen and its app bar. Interactions are dispatched as [TimedTestAction]s.
 */
interface TimedTestMapper {

    /**
     * The screen: the instructions until the test starts, then the remaining time, then the result.
     */
    fun map(input: TimedTestInput): GroveSectionList

    /**
     * The app bar, which only lets the participant leave while no test is in progress. A test that
     * continued after the app was closed can be cancelled.
     */
    fun mapAppBar(
        state: TimedTestState,
        actionSink: ActionSink<TimedTestAction>,
    ): GroveAppBar
}

/**
 * What the timed test screen is built from.
 *
 * @param test the test the screen is for
 * @param state what the test is doing
 * @param problem what kept the test from starting, if anything
 * @param scope the scope the remaining time is followed in
 * @param actionSink receives the screen's interactions
 */
data class TimedTestInput(
    val test: TimedWalkingTestConfiguration,
    val state: TimedTestState,
    val problem: TimedTestProblem?,
    val scope: CoroutineScope,
    val actionSink: ActionSink<TimedTestAction>,
)

/**
 * Default [TimedTestMapper] implementation.
 */
class TimedTestMapperImpl(
    private val resultMapper: TimedTestResultRowMapper,
    private val timeProvider: TimeProvider,
) : TimedTestMapper {

    override fun map(input: TimedTestInput) = groveSectionList {
        section(key = HEADER_KEY) {
            content(
                key = HEADER_KEY,
                content = TimedTestHeader(
                    icon = ImageResource(
                        image = when (input.test.kind) {
                            TimedWalkingTestConfiguration.Kind.WALKING -> Icons.AutoMirrored.Filled.DirectionsWalk
                            TimedWalkingTestConfiguration.Kind.RUNNING -> Icons.AutoMirrored.Filled.DirectionsRun
                        },
                    ),
                    title = resultMapper.mapTitle(test = input.test),
                ),
            )
        }
        when (val state = input.state) {
            TimedTestState.Idle -> instructions(
                input = input,
                startTitle = MHCStrings.timed_test_start,
            )
            is TimedTestState.Running -> countdown(
                remaining = remaining(
                    end = state.test.end,
                    scope = input.scope,
                ),
                message = MHCStrings.timed_test_running,
            )
            is TimedTestState.Finishing -> countdown(
                remaining = MutableStateFlow(format(remaining = Duration.ZERO)),
                message = MHCStrings.timed_test_finishing,
            )
            is TimedTestState.Finished -> {
                section(key = RESULT_KEY) {
                    title(MHCStrings.timed_test_complete)
                    card(key = RESULT_KEY) { rows(resultMapper.map(result = state.result)) }
                }
                instructions(
                    input = input,
                    startTitle = MHCStrings.timed_test_restart,
                )
            }
            is TimedTestState.Interrupted -> {
                message(
                    key = INTERRUPTED_KEY,
                    text = MHCStrings.timed_test_interrupted,
                )
                instructions(
                    input = input,
                    startTitle = MHCStrings.timed_test_restart,
                )
            }
        }
    }

    override fun mapAppBar(
        state: TimedTestState,
        actionSink: ActionSink<TimedTestAction>,
    ) = groveAppBar {
        when {
            state is TimedTestState.Running && state.isRecovered -> action(
                content = AppBarTextAction(
                    title = StringResource(MHCStrings.timed_test_cancel),
                    enabled = MutableStateFlow(true),
                    action = { actionSink.push(TimedTestAction.CancelSelected) },
                ),
            )
            state is TimedTestState.Running || state is TimedTestState.Finishing -> Unit
            else -> close { actionSink.push(TimedTestAction.Close) }
        }
    }

    /**
     * The time left until [end], updated every second.
     */
    private fun remaining(end: Instant, scope: CoroutineScope): StateFlow<StringResource> = flow {
        while (true) {
            emit(format(remaining = Duration.between(timeProvider.nowInstant(), end)))
            delay(COUNTDOWN_INTERVAL)
        }
    }.stateIn(
        scope = scope,
        started = SharingStarted.WhileSubscribed(),
        initialValue = format(remaining = Duration.between(timeProvider.nowInstant(), end)),
    )

    private fun format(remaining: Duration): StringResource {
        val seconds = remaining.plusMillis(MILLIS_PER_SECOND - 1).seconds.coerceAtLeast(0)
        return StringResource(
            MHCStrings.timed_test_remaining,
            seconds / SECONDS_PER_MINUTE,
            seconds % SECONDS_PER_MINUTE,
        )
    }

    private fun GroveSectionListBuilderScope.countdown(remaining: StateFlow<StringResource>, @StringRes message: Int) {
        section(key = COUNTDOWN_KEY) {
            content(
                key = COUNTDOWN_KEY,
                content = TimedTestCountdown(
                    remaining = remaining,
                    message = StringResource(message),
                ),
            )
        }
    }

    private fun GroveSectionListBuilderScope.instructions(input: TimedTestInput, @StringRes startTitle: Int) {
        val isWalk = input.test.kind == TimedWalkingTestConfiguration.Kind.WALKING
        val referenceUrl = if (isWalk) WALK_REFERENCE_URL else RUN_REFERENCE_URL
        val purpose = if (isWalk) MHCStrings.timed_test_walk_purpose else MHCStrings.timed_test_run_purpose
        val howTo = if (isWalk) MHCStrings.timed_test_walk_how_to else MHCStrings.timed_test_run_how_to
        section(key = INSTRUCTIONS_KEY) {
            card(key = INSTRUCTIONS_KEY) {
                row(
                    key = "purpose",
                    content = TextRow(text = StringResource(purpose)),
                )
                if (!isWalk) {
                    row(
                        key = "warm-up",
                        content = TextRow(text = StringResource(MHCStrings.timed_test_run_warm_up)),
                    )
                }
                row(
                    key = "how-to",
                    content = TextRow(text = StringResource(howTo)),
                )
                row(
                    key = "reference",
                    content = link(
                        text = MHCStrings.timed_test_reference,
                        input = input,
                        action = TimedTestAction.ReferenceSelected(url = referenceUrl),
                    ),
                )
            }
            footer(MHCStrings.timed_test_warning)
        }
        problem(input = input)
        section(key = START_KEY) {
            content(
                key = START_KEY,
                content = AsyncTextButton(
                    title = StringResource(startTitle),
                    action = { input.actionSink.push(TimedTestAction.StartSelected) },
                ),
            )
        }
    }

    private fun GroveSectionListBuilderScope.problem(input: TimedTestInput) {
        when (input.problem) {
            TimedTestProblem.MissingPermission -> message(
                key = PROBLEM_KEY,
                text = MHCStrings.timed_test_missing_permission,
                link = link(
                    text = MHCStrings.timed_test_open_settings,
                    input = input,
                    action = TimedTestAction.SettingsSelected,
                ),
            )
            TimedTestProblem.MissingHeight -> message(
                key = PROBLEM_KEY,
                text = MHCStrings.timed_test_missing_height,
                link = link(
                    text = MHCStrings.timed_test_enter_height,
                    input = input,
                    action = TimedTestAction.DemographicsSelected,
                ),
            )
            TimedTestProblem.NoStepCounter -> message(
                key = PROBLEM_KEY,
                text = MHCStrings.timed_test_no_step_counter,
            )
            null -> Unit
        }
    }

    private fun GroveSectionListBuilderScope.message(
        key: String,
        @StringRes text: Int,
        link: ExternalLink? = null,
    ) {
        section(key = key) {
            card(key = key) {
                row(
                    key = "text",
                    content = TextRow(text = StringResource(text)),
                )
                link?.let {
                    row(
                        key = "link",
                        content = it,
                    )
                }
            }
        }
    }

    private fun link(
        @StringRes text: Int,
        input: TimedTestInput,
        action: TimedTestAction,
    ) = ExternalLink(
        text = StringResource(text),
        padding = { Spacings.medium },
        onClicked = { input.actionSink.push(action) },
    )

    private companion object {
        const val HEADER_KEY = "header"
        const val COUNTDOWN_KEY = "countdown"
        const val RESULT_KEY = "result"
        const val INTERRUPTED_KEY = "interrupted"
        const val INSTRUCTIONS_KEY = "instructions"
        const val PROBLEM_KEY = "problem"
        const val START_KEY = "start"
        const val MILLIS_PER_SECOND = 1_000L
        const val SECONDS_PER_MINUTE = 60
        val COUNTDOWN_INTERVAL = 1.seconds
        const val WALK_REFERENCE_URL = "https://mhc-6mwts.streamlit.app"
        const val RUN_REFERENCE_URL =
            "https://www.ptdirect.com/training-delivery/client-assessment/cooper-12-minute-run-a-predictive-test-of-vo2max"
    }
}
