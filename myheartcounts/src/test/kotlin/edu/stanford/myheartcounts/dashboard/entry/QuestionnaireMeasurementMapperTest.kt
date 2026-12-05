//
// This source file is part of the My Heart Counts Android open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package edu.stanford.myheartcounts.dashboard.entry

import com.google.common.truth.Truth.assertThat
import dev.ohs.fhir.model.r4.Code
import dev.ohs.fhir.model.r4.Coding
import dev.ohs.fhir.model.r4.Extension
import dev.ohs.fhir.model.r4.Quantity
import dev.ohs.fhir.model.r4.Questionnaire
import dev.ohs.fhir.model.r4.QuestionnaireResponse
import dev.ohs.fhir.model.r4.Uri
import dev.ohs.fhir.model.r4.terminologies.QuestionnaireItemType
import edu.stanford.myheartcounts.dashboard.HeartScoreComponent
import org.grovealliance.core.foundation.FakeTimeProvider
import org.grovealliance.questionnaire.fixtures.DateTimeFixtures
import org.grovealliance.questionnaire.fixtures.QuantityFixtures
import org.grovealliance.questionnaire.fixtures.QuestionnaireFixtures
import org.grovealliance.questionnaire.fixtures.QuestionnaireItemFixtures
import org.grovealliance.questionnaire.fixtures.QuestionnaireResponseFixtures
import org.grovealliance.questionnaire.fixtures.QuestionnaireResponseItemFixtures
import org.junit.Before
import org.junit.Test
import java.time.Instant
import dev.ohs.fhir.model.r4.Boolean as FhirBoolean

class QuestionnaireMeasurementMapperTest {
    private val timeProvider = FakeTimeProvider()
    private val mapper = QuestionnaireMeasurementMapperImpl(timeProvider = timeProvider)

    @Before
    fun setup() {
        timeProvider.setNow(instant = NOW)
    }

    @Test
    fun `a complete response reports a blood pressure and a glucose reading at its authored time`() {
        // given
        val response = response(
            systolic = millimetresOfMercury(value = 120.0),
            diastolic = millimetresOfMercury(value = 80.0),
            glucose = listOf(QuantityFixtures.create(value = 95.0, unit = "mg/dL")),
        )

        // when
        val entries = mapper.mapEntries(
            response = response,
            questionnaire = questionnaire(),
        ).getOrThrow()

        // then
        val pressure = entries.filterIsInstance<HeartScoreEntry.Pressure>().single()
        val glucose = entries.filterIsInstance<HeartScoreEntry.Quantity>().single()
        assertThat(pressure.systolic).isEqualTo(120.0)
        assertThat(pressure.diastolic).isEqualTo(80.0)
        assertThat(pressure.date).isEqualTo(AUTHORED)
        assertThat(glucose.component).isEqualTo(HeartScoreComponent.BloodGlucose)
        assertThat(glucose.value).isEqualTo(95.0)
        assertThat(glucose.date).isEqualTo(AUTHORED)
    }

    @Test
    fun `unanswered measurements report nothing`() {
        // when
        val entries = mapper.mapEntries(
            response = response(),
            questionnaire = questionnaire(),
        ).getOrThrow()

        // then
        assertThat(entries).isEmpty()
    }

    @Test
    fun `a blood pressure answered in part refuses the whole response`() {
        // given
        val response = response(
            systolic = millimetresOfMercury(value = 120.0),
            glucose = listOf(QuantityFixtures.create(value = 95.0, unit = "mg/dL")),
        )

        // when
        val result = mapper.mapEntries(
            response = response,
            questionnaire = questionnaire(),
        )

        // then
        assertThat(result.isFailure).isTrue()
    }

    @Test
    fun `an answer in another unit refuses the whole response`() {
        // given
        val response = response(
            systolic = millimetresOfMercury(value = 120.0),
            diastolic = millimetresOfMercury(value = 80.0),
            glucose = listOf(QuantityFixtures.create(value = 5.3, unit = "mmol/L")),
        )

        // when
        val result = mapper.mapEntries(
            response = response,
            questionnaire = questionnaire(),
        )

        // then
        assertThat(result.isFailure).isTrue()
    }

    @Test
    fun `a measurement answered more than once refuses the whole response`() {
        // given
        val response = response(
            glucose = listOf(
                QuantityFixtures.create(value = 95.0, unit = "mg/dL"),
                QuantityFixtures.create(value = 99.0, unit = "mg/dL"),
            ),
        )

        // when
        val result = mapper.mapEntries(
            response = response,
            questionnaire = questionnaire(),
        )

        // then
        assertThat(result.isFailure).isTrue()
    }

    @Test
    fun `only questions marked for extraction report measurements`() {
        // given
        val questionnaire = questionnaire(glucoseMarking = null)

        // when
        val entries = mapper.mapEntries(
            response = response(glucose = listOf(QuantityFixtures.create(value = 95.0, unit = "mg/dL"))),
            questionnaire = questionnaire,
        ).getOrThrow()

        // then
        assertThat(entries).isEmpty()
    }

    @Test
    fun `a marked measurement that cannot be recorded is left out`() {
        // given
        val questionnaire = questionnaire(
            extraItems = listOf(measurement(linkId = "hdl", code = "2085-9", marking = measured())),
        )
        val response = response(
            glucose = listOf(QuantityFixtures.create(value = 95.0, unit = "mg/dL")),
            extraItems = listOf(
                QuestionnaireResponseItemFixtures.create(
                    linkId = "hdl",
                    answers = listOf(QuantityFixtures.create(value = 50.0, unit = "mg/dL")),
                ),
            ),
        )

        // when
        val entries = mapper.mapEntries(
            response = response,
            questionnaire = questionnaire,
        ).getOrThrow()

        // then
        assertThat(entries.map { (it as HeartScoreEntry.Quantity).component }).containsExactly(HeartScoreComponent.BloodGlucose)
    }

    @Test
    fun `a response without an authored time is dated now`() {
        // given
        val response = response(
            glucose = listOf(QuantityFixtures.create(value = 95.0, unit = "mg/dL")),
            authored = null,
        )

        // when
        val entries = mapper.mapEntries(
            response = response,
            questionnaire = questionnaire(),
        ).getOrThrow()

        // then
        assertThat(entries.single().date).isEqualTo(NOW)
    }

    private fun questionnaire(
        glucoseMarking: Extension.Value? = measured(),
        extraItems: List<Questionnaire.Item> = emptyList(),
    ): Questionnaire = QuestionnaireFixtures.create(
        items = listOf(
            measurement(
                linkId = PANEL_LINK_ID,
                code = "85354-9",
                marking = measured(),
                type = QuestionnaireItemType.Group,
                items = listOf(
                    measurement(linkId = SYSTOLIC_LINK_ID, code = "8480-6", marking = component()),
                    measurement(linkId = DIASTOLIC_LINK_ID, code = "8462-4", marking = component()),
                ),
            ),
            measurement(linkId = GLUCOSE_LINK_ID, code = "2339-0", marking = glucoseMarking),
        ) + extraItems,
    )

    private fun measurement(
        linkId: String,
        code: String,
        marking: Extension.Value?,
        type: QuestionnaireItemType = QuestionnaireItemType.Decimal,
        items: List<Questionnaire.Item> = emptyList(),
    ): Questionnaire.Item = QuestionnaireItemFixtures.create(
        linkId = linkId,
        type = type,
        codes = listOf(
            Coding(
                system = Uri(value = "http://loinc.org"),
                code = Code(value = code),
            ),
        ),
        extensions = listOfNotNull(
            marking?.let {
                Extension(
                    url = OBSERVATION_EXTRACT_URL,
                    `value` = it,
                )
            },
        ),
        items = items,
    )

    private fun measured(): Extension.Value = Extension.Value.Boolean(FhirBoolean(value = true))

    private fun component(): Extension.Value = Extension.Value.Code(Code(value = "component"))

    private fun response(
        systolic: Quantity? = null,
        diastolic: Quantity? = null,
        glucose: List<Quantity> = emptyList(),
        extraItems: List<QuestionnaireResponse.Item> = emptyList(),
        authored: Instant? = AUTHORED,
    ): QuestionnaireResponse = QuestionnaireResponseFixtures.create(
        authored = authored?.let { DateTimeFixtures.create(value = it.toString()) },
        items = listOf(
            QuestionnaireResponseItemFixtures.create(
                linkId = PANEL_LINK_ID,
                items = listOf(
                    QuestionnaireResponseItemFixtures.create(linkId = SYSTOLIC_LINK_ID, answers = listOfNotNull(systolic)),
                    QuestionnaireResponseItemFixtures.create(linkId = DIASTOLIC_LINK_ID, answers = listOfNotNull(diastolic)),
                ),
            ),
            QuestionnaireResponseItemFixtures.create(linkId = GLUCOSE_LINK_ID, answers = glucose),
        ) + extraItems,
    )

    private fun millimetresOfMercury(value: Double): Quantity = QuantityFixtures.create(value = value, unit = "mm[Hg]")

    private companion object {
        const val OBSERVATION_EXTRACT_URL = "http://hl7.org/fhir/uv/sdc/StructureDefinition/sdc-questionnaire-observationExtract"
        const val PANEL_LINK_ID = "blood-pressure-panel"
        const val SYSTOLIC_LINK_ID = "systolic"
        const val DIASTOLIC_LINK_ID = "diastolic"
        const val GLUCOSE_LINK_ID = "glucose"
        val AUTHORED: Instant = Instant.parse("2026-01-01T09:30:00Z")
        val NOW: Instant = Instant.parse("2026-01-01T12:00:00Z")
    }
}
