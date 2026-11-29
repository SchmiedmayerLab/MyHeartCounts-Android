//
// This source file is part of the My Heart Counts Android open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package edu.stanford.myheartcounts.dashboard.score

import com.google.common.truth.Truth.assertThat
import edu.stanford.myheartcounts.MHCStrings
import edu.stanford.myheartcounts.dashboard.HeartHealthFixtures
import edu.stanford.myheartcounts.dashboard.HeartScoreComponent
import edu.stanford.myheartcounts.dashboard.HeartScoreGaugeMapperImpl
import edu.stanford.myheartcounts.dashboard.ui.DataEntryRow
import edu.stanford.myheartcounts.dashboard.ui.Gauge
import edu.stanford.myheartcounts.dashboard.ui.GaugeCard
import org.grovealliance.ui.ActionSource
import org.grovealliance.ui.GroveSection
import org.grovealliance.ui.GroveSectionList
import org.grovealliance.ui.ItemDisplayRow
import org.grovealliance.ui.StringResource
import org.junit.Test
import java.time.Instant

class HeartHealthScoreMapperTest {

    private val mapper = HeartHealthScoreMapperImpl(gaugeMapper = HeartScoreGaugeMapperImpl())
    private val actions = mutableListOf<HeartHealthScoreAction>()
    private val actionSink = ActionSource<HeartHealthScoreAction> { actions += it }.sink<HeartHealthScoreAction>()

    @Test
    fun `names how many factors the score is based on`() {
        // when
        val layout = map(scored = setOf(HeartScoreComponent.Sleep, HeartScoreComponent.Diet))

        // then
        val card = layout.content<GaugeCard>(sectionKey = "score")
        assertThat(card.gauge.label?.caption).isEqualTo(
            Gauge.Caption.Description(text = StringResource(MHCStrings.heart_score_sheet_based_on, 2, 9)),
        )
    }

    @Test
    fun `lists the scored factors, opening their details`() {
        // given
        val layout = map(scored = setOf(HeartScoreComponent.Sleep))
        val row = layout.rows<ItemDisplayRow>(sectionKey = "with-data").single()

        // when
        row.onClick?.invoke()

        // then
        assertThat(row.label).isEqualTo(StringResource(HeartScoreComponent.Sleep.title))
        assertThat(row.value).isEqualTo(StringResource("80"))
        assertThat(actions).containsExactly(HeartHealthScoreAction.ComponentSelected(component = HeartScoreComponent.Sleep))
    }

    @Test
    fun `lists the factors to complete easiest first, then those collected automatically`() {
        // when
        val layout = map(scored = setOf(HeartScoreComponent.Diet, HeartScoreComponent.BloodPressure))

        // then
        val titles = layout.rows<DataEntryRow>(sectionKey = "complete").map { it.title }
        assertThat(titles).containsExactly(
            StringResource(HeartScoreComponent.NicotineExposure.title),
            StringResource(HeartScoreComponent.BodyMassIndex.title),
            StringResource(HeartScoreComponent.MentalWellbeing.title),
            StringResource(HeartScoreComponent.BloodGlucose.title),
            StringResource(HeartScoreComponent.BloodLipids.title),
            StringResource(HeartScoreComponent.ExerciseMinutes.title),
            StringResource(HeartScoreComponent.Sleep.title),
        ).inOrder()
    }

    @Test
    fun `adds data from a factor the participant can enter`() {
        // given
        val row = map(scored = emptySet()).rows<DataEntryRow>(sectionKey = "complete").first()

        // when
        row.onClick?.invoke()

        // then
        assertThat(actions).containsExactly(
            HeartHealthScoreAction.AddDataSelected(component = HeartScoreComponent.NicotineExposure),
        )
    }

    @Test
    fun `offers no data entry for factors collected automatically`() {
        // when
        val row = map(scored = emptySet()).rows<DataEntryRow>(sectionKey = "complete").last()

        // then
        assertThat(row.hint).isEqualTo(StringResource(MHCStrings.heart_score_hint_automatic))
        assertThat(row.onClick).isNull()
    }

    @Test
    fun `leaves out the sections without factors`() {
        // when
        val keys = map(scored = HeartHealthFixtures.SHOWN_COMPONENTS.toSet()).sections.map { it.key }

        // then
        assertThat(keys).containsExactly("score", "calculation", "with-data").inOrder()
    }

    private fun map(scored: Set<HeartScoreComponent>) = mapper.map(
        input = HeartHealthScoreInput(
            scores = HeartHealthFixtures.scores(
                overall = null,
                scored = scored,
                score = SCORE,
                measuredAt = Instant.parse("2026-01-01T08:00:00Z"),
            ),
            actionSink = actionSink,
        ),
    )

    private inline fun <reified T> GroveSectionList.content(sectionKey: String): T =
        sections.single { it.key == sectionKey }.elements
            .filterIsInstance<GroveSection.Element.Content>()
            .single().content as T

    private inline fun <reified T> GroveSectionList.rows(sectionKey: String): List<T> =
        sections.single { it.key == sectionKey }.elements
            .filterIsInstance<GroveSection.Element.Card>()
            .single().rows.map { it.content as T }

    private companion object {
        const val SCORE = 0.8
    }
}
