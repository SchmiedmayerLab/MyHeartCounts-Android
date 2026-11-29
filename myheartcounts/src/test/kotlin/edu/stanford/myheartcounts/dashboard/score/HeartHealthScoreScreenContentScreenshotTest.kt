//
// This source file is part of the My Heart Counts Android open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package edu.stanford.myheartcounts.dashboard.score

import edu.stanford.myheartcounts.MHCStrings
import edu.stanford.myheartcounts.dashboard.HeartScoreComponent
import edu.stanford.myheartcounts.dashboard.ui.DataEntryRow
import edu.stanford.myheartcounts.dashboard.ui.Gauge
import edu.stanford.myheartcounts.dashboard.ui.GaugeCard
import edu.stanford.myheartcounts.ui.TextRow
import kotlinx.coroutines.flow.MutableStateFlow
import org.grovealliance.testing.screenshot.ScreenshotTest
import org.grovealliance.ui.CardRow
import org.grovealliance.ui.GroveScaffoldState
import org.grovealliance.ui.ItemDisplayRow
import org.grovealliance.ui.StringResource
import org.grovealliance.ui.groveAppBar
import org.grovealliance.ui.groveSectionList
import org.grovealliance.ui.theme.ColorToken
import org.junit.Test

class HeartHealthScoreScreenContentScreenshotTest : ScreenshotTest() {

    @Test
    fun `HeartHealthScoreScreenContent screenshot`() {
        val screen = HeartHealthScoreScreenContent(
            scaffoldState = GroveScaffoldState(
                appBar = groveAppBar {
                    title(MHCStrings.heart_score_sheet_title)
                    close {}
                },
            ),
            state = MutableStateFlow(
                HeartHealthScoreLayoutState.Content(
                    layout = groveSectionList {
                        section(key = "score") {
                            content(key = "score", content = scoreCard())
                        }
                        section(key = "calculation") {
                            title(MHCStrings.heart_score_sheet_calculation_title)
                            card(key = "calculation") {
                                row(
                                    key = "explainer",
                                    content = TextRow(text = StringResource(MHCStrings.heart_score_sheet_calculation_explainer)),
                                )
                                row(key = "minimum", content = minimumRow())
                            }
                        }
                        section(key = "with-data") {
                            title(MHCStrings.heart_score_sheet_with_data_title)
                            card(key = "with-data") {
                                rows(listOf(scoredRow(component = HeartScoreComponent.Sleep, score = "80")))
                            }
                        }
                        section(key = "complete") {
                            title(MHCStrings.heart_score_sheet_complete_title)
                            card(key = "complete") {
                                rows(missingRows())
                            }
                            footer(MHCStrings.heart_score_sheet_complete_footer)
                        }
                    },
                ),
            ),
        )

        screenshot { screen.Content() }
    }

    private fun minimumRow() = TextRow(text = StringResource(MHCStrings.heart_score_sheet_minimum, 3))

    private fun scoreCard() = GaugeCard(
        gauge = Gauge(
            progress = null,
            colors = listOf(ColorToken.Outline),
            lineWidth = Gauge.defaultLineWidth * 2,
            size = Gauge.Size.Large,
            label = Gauge.Label(
                value = StringResource(MHCStrings.heart_health_no_score),
                caption = Gauge.Caption.Description(text = StringResource(MHCStrings.heart_score_sheet_based_on, 1, 9)),
            ),
        ),
        onClick = null,
    )

    private fun scoredRow(component: HeartScoreComponent, score: String) = CardRow(
        key = component.name,
        content = ItemDisplayRow(
            leadingImage = null,
            label = StringResource(component.title),
            value = StringResource(score),
            showArrow = true,
            onClick = {},
        ),
    )

    private fun missingRows() = listOf(
        missingRow(component = HeartScoreComponent.NicotineExposure, hint = MHCStrings.heart_score_hint_one_question, canAdd = true),
        missingRow(component = HeartScoreComponent.BodyMassIndex, hint = MHCStrings.heart_score_hint_height_weight, canAdd = true),
        missingRow(component = HeartScoreComponent.ExerciseMinutes, hint = MHCStrings.heart_score_hint_automatic, canAdd = false),
    )

    private fun missingRow(component: HeartScoreComponent, hint: Int, canAdd: Boolean) = CardRow(
        key = component.name,
        content = DataEntryRow(
            title = StringResource(component.title),
            hint = StringResource(hint),
            addDataLabel = StringResource(MHCStrings.heart_entry_add_data),
            onClick = if (canAdd) ({}) else null,
        ),
    )
}
