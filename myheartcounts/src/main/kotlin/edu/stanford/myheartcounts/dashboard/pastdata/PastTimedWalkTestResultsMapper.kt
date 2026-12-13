//
// This source file is part of the My Heart Counts Android open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package edu.stanford.myheartcounts.dashboard.pastdata

import edu.stanford.myheartcounts.MHCStrings
import edu.stanford.myheartcounts.dashboard.pastdata.ui.PastTimedWalkTestResultsLayout
import edu.stanford.myheartcounts.task.AlwaysAvailableTask
import edu.stanford.myheartcounts.timedtest.TimedTestResult
import edu.stanford.myheartcounts.timedtest.TimedTestResultRowMapper
import edu.stanford.myheartcounts.ui.TextRow
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import org.grovealliance.ui.ActionSink
import org.grovealliance.ui.GroveAppBar
import org.grovealliance.ui.GroveSectionList
import org.grovealliance.ui.GroveSectionListBuilderScope
import org.grovealliance.ui.ItemDisplayRow
import org.grovealliance.ui.StringResource
import org.grovealliance.ui.groveAppBar
import org.grovealliance.ui.groveSectionList

/**
 * Builds the past timed test results screen: the tests to take, the list of results, the open
 * result and the app bar. Interactions are dispatched as [PastTimedWalkTestResultsAction]s.
 */
interface PastTimedWalkTestResultsMapper {

    /**
     * The tests to take and the list of [PastTimedWalkTestResultsInput.results], showing the details
     * of [PastTimedWalkTestResultsInput.open] while a result is open.
     */
    fun map(input: PastTimedWalkTestResultsInput): PastTimedWalkTestResultsLayout

    /**
     * The app bar of the list, or of the [open] result while one is open.
     */
    fun mapAppBar(
        open: TimedTestResult?,
        actionSink: ActionSink<PastTimedWalkTestResultsAction>,
    ): GroveAppBar
}

/**
 * What the past timed test results screen is built from.
 *
 * @param results the participant's results, newest first
 * @param open the open result, if any
 * @param canTakeTests whether the participant may take a new test from this screen
 * @param scope the scope the screen's state is followed in
 * @param actionSink receives the screen's interactions
 */
data class PastTimedWalkTestResultsInput(
    val results: StateFlow<List<TimedTestResult>>,
    val open: StateFlow<TimedTestResult?>,
    val canTakeTests: Boolean,
    val scope: CoroutineScope,
    val actionSink: ActionSink<PastTimedWalkTestResultsAction>,
)

/**
 * Default [PastTimedWalkTestResultsMapper] implementation, naming and describing each result through
 * [resultMapper].
 */
class PastTimedWalkTestResultsMapperImpl(
    private val resultMapper: TimedTestResultRowMapper,
) : PastTimedWalkTestResultsMapper {

    override fun map(input: PastTimedWalkTestResultsInput) = PastTimedWalkTestResultsLayout(
        list = input.results
            .map { list(results = it, input = input) }
            .stateIn(
                scope = input.scope,
                started = SharingStarted.Eagerly,
                initialValue = list(
                    results = input.results.value,
                    input = input,
                ),
            ),
        details = input.open
            .map { it?.let(::details) }
            .stateIn(
                scope = input.scope,
                started = SharingStarted.Eagerly,
                initialValue = input.open.value?.let(::details),
            ),
        onBack = { input.actionSink.push(PastTimedWalkTestResultsAction.Back) },
    )

    override fun mapAppBar(
        open: TimedTestResult?,
        actionSink: ActionSink<PastTimedWalkTestResultsAction>,
    ) = groveAppBar {
        if (open == null) {
            back { actionSink.push(PastTimedWalkTestResultsAction.Close) }
            title(MHCStrings.heart_health_past_results)
        } else {
            back { actionSink.push(PastTimedWalkTestResultsAction.Back) }
            title(resultMapper.mapTitle(test = open.test))
        }
    }

    private fun list(
        results: List<TimedTestResult>,
        input: PastTimedWalkTestResultsInput,
    ): GroveSectionList = groveSectionList {
        if (input.canTakeTests) newTests(actionSink = input.actionSink)
        section(key = PAST_TESTS_KEY) {
            title(MHCStrings.timed_test_past_tests)
            if (results.isEmpty()) {
                content(
                    key = EMPTY_KEY,
                    content = TextRow(text = StringResource(MHCStrings.timed_test_past_empty)),
                )
            } else {
                card(key = PAST_TESTS_KEY) {
                    results.forEach { result ->
                        row(
                            key = result.id.toString(),
                            content = ItemDisplayRow(
                                leadingImage = resultMapper.mapIcon(test = result.test),
                                label = resultMapper.mapTitle(test = result.test),
                                value = resultMapper.mapDate(
                                    result = result,
                                    includesTime = false,
                                ),
                                showArrow = true,
                                onClick = { input.actionSink.push(PastTimedWalkTestResultsAction.ResultSelected(id = result.id)) },
                            ),
                        )
                    }
                }
            }
        }
    }

    private fun GroveSectionListBuilderScope.newTests(actionSink: ActionSink<PastTimedWalkTestResultsAction>) =
        section(key = NEW_TEST_KEY) {
            title(MHCStrings.timed_test_past_new_test)
            card(key = NEW_TEST_KEY) {
                AlwaysAvailableTask.entries.forEach { task ->
                    val test = task.timedTest ?: return@forEach
                    row(
                        key = task.name,
                        content = ItemDisplayRow(
                            leadingImage = resultMapper.mapIcon(test = test),
                            label = StringResource(task.titleId),
                            value = null,
                            showArrow = true,
                            onClick = { actionSink.push(PastTimedWalkTestResultsAction.TestSelected(task = task)) },
                        ),
                    )
                }
            }
        }

    private fun details(result: TimedTestResult): GroveSectionList = groveSectionList {
        section(key = RESULT_KEY) {
            card(key = RESULT_KEY) { rows(resultMapper.map(result = result)) }
        }
    }

    private companion object {
        const val NEW_TEST_KEY = "new-test"
        const val PAST_TESTS_KEY = "past-tests"
        const val EMPTY_KEY = "empty"
        const val RESULT_KEY = "result"
    }
}
