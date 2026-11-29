//
// This source file is part of the My Heart Counts Android open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package edu.stanford.myheartcounts.dashboard.score

import androidx.annotation.StringRes
import edu.stanford.myheartcounts.MHCStrings
import edu.stanford.myheartcounts.dashboard.HeartHealthScores
import edu.stanford.myheartcounts.dashboard.HeartScoreComponent
import edu.stanford.myheartcounts.dashboard.HeartScoreGaugeMapper
import edu.stanford.myheartcounts.dashboard.HeartScoreResult
import edu.stanford.myheartcounts.dashboard.ui.DataEntryRow
import edu.stanford.myheartcounts.dashboard.ui.GaugeCard
import edu.stanford.myheartcounts.ui.TextRow
import org.grovealliance.ui.ActionSink
import org.grovealliance.ui.CardRow
import org.grovealliance.ui.GroveSectionList
import org.grovealliance.ui.ItemDisplayRow
import org.grovealliance.ui.StringResource
import org.grovealliance.ui.groveSectionList

/**
 * Builds the explanation of the overall heart health score from the participant's scores.
 */
interface HeartHealthScoreMapper {

    /**
     * Maps [input] into the layout to render.
     */
    fun map(input: HeartHealthScoreInput): GroveSectionList
}

/**
 * The data the explanation of the overall score is built from.
 *
 * @param scores the participant's scores
 * @param actionSink receives the explanation's intents
 */
data class HeartHealthScoreInput(
    val scores: HeartHealthScores,
    val actionSink: ActionSink<HeartHealthScoreAction>,
)

/**
 * Shows the overall score with how many factors it is based on, explains the calculation, lists the
 * scored factors, each opening its details, and the unscored ones: first those the participant can
 * add data for, easiest first, then those collected automatically.
 */
class HeartHealthScoreMapperImpl(
    private val gaugeMapper: HeartScoreGaugeMapper,
) : HeartHealthScoreMapper {

    override fun map(input: HeartHealthScoreInput) = groveSectionList {
        val scored = input.scores.components.filter { it.score != null }
        val unscored = input.scores.components.filter { it.score == null }
        section(key = SCORE_KEY) {
            content(
                key = SCORE_KEY,
                content = GaugeCard(
                    gauge = gaugeMapper.mapOverall(
                        score = input.scores.overall,
                        note = StringResource(
                            MHCStrings.heart_score_sheet_based_on,
                            scored.size,
                            input.scores.components.size,
                        ),
                    ),
                    onClick = null,
                ),
            )
        }
        section(key = CALCULATION_KEY) {
            title(MHCStrings.heart_score_sheet_calculation_title)
            card(key = CALCULATION_KEY) {
                row(
                    key = EXPLAINER_KEY,
                    content = TextRow(text = StringResource(MHCStrings.heart_score_sheet_calculation_explainer)),
                )
                row(
                    key = MINIMUM_KEY,
                    content = TextRow(
                        text = StringResource(MHCStrings.heart_score_sheet_minimum, HeartHealthScores.MIN_SCORED_COMPONENTS),
                    ),
                )
            }
        }
        if (scored.isNotEmpty()) {
            section(key = WITH_DATA_KEY) {
                title(MHCStrings.heart_score_sheet_with_data_title)
                card(key = WITH_DATA_KEY) {
                    rows(scored.map { scoredRow(result = it, actionSink = input.actionSink) })
                }
            }
        }
        if (unscored.isNotEmpty()) {
            section(key = COMPLETE_KEY) {
                title(MHCStrings.heart_score_sheet_complete_title)
                card(key = COMPLETE_KEY) {
                    val missing = unscored.map { it.component }
                    val enterable = ENTRY_ORDER.filter { it in missing }
                    rows((enterable + (missing - enterable.toSet())).map { missingRow(component = it, actionSink = input.actionSink) })
                }
                footer(MHCStrings.heart_score_sheet_complete_footer)
            }
        }
    }

    private fun scoredRow(
        result: HeartScoreResult,
        actionSink: ActionSink<HeartHealthScoreAction>,
    ) = CardRow(
        key = result.component.name,
        content = ItemDisplayRow(
            leadingImage = null,
            label = StringResource(result.component.title),
            value = gaugeMapper.mapScoreText(score = result.score),
            showArrow = true,
            onClick = { actionSink.push(HeartHealthScoreAction.ComponentSelected(component = result.component)) },
        ),
    )

    private fun missingRow(
        component: HeartScoreComponent,
        actionSink: ActionSink<HeartHealthScoreAction>,
    ) = CardRow(
        key = component.name,
        content = DataEntryRow(
            title = StringResource(component.title),
            hint = StringResource(hint(component = component)),
            addDataLabel = StringResource(MHCStrings.heart_entry_add_data),
            onClick = if (component in ENTRY_ORDER) {
                { actionSink.push(HeartHealthScoreAction.AddDataSelected(component = component)) }
            } else {
                null
            },
        ),
    )

    @StringRes
    private fun hint(component: HeartScoreComponent): Int = when (component) {
        HeartScoreComponent.NicotineExposure -> MHCStrings.heart_score_hint_one_question
        HeartScoreComponent.BodyMassIndex -> MHCStrings.heart_score_hint_height_weight
        HeartScoreComponent.MentalWellbeing -> MHCStrings.heart_score_hint_five_questions
        HeartScoreComponent.Diet -> MHCStrings.heart_score_hint_diet
        HeartScoreComponent.BloodPressure -> MHCStrings.heart_score_hint_blood_pressure
        HeartScoreComponent.BloodGlucose -> MHCStrings.heart_score_hint_blood_glucose
        HeartScoreComponent.BloodLipids -> MHCStrings.heart_score_hint_lab_result
        HeartScoreComponent.ExerciseMinutes,
        HeartScoreComponent.StepCount,
        HeartScoreComponent.Sleep,
        -> MHCStrings.heart_score_hint_automatic
    }

    private companion object {
        const val SCORE_KEY = "score"
        const val CALCULATION_KEY = "calculation"
        const val EXPLAINER_KEY = "explainer"
        const val MINIMUM_KEY = "minimum"
        const val WITH_DATA_KEY = "with-data"
        const val COMPLETE_KEY = "complete"

        /**
         * The factors the participant can add data for, from the easiest to the hardest to provide.
         */
        val ENTRY_ORDER = listOf(
            HeartScoreComponent.NicotineExposure,
            HeartScoreComponent.BodyMassIndex,
            HeartScoreComponent.MentalWellbeing,
            HeartScoreComponent.Diet,
            HeartScoreComponent.BloodPressure,
            HeartScoreComponent.BloodGlucose,
            HeartScoreComponent.BloodLipids,
        )
    }
}
