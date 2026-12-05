//
// This source file is part of the My Heart Counts Android open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package edu.stanford.myheartcounts.dashboard.entry

import dev.ohs.fhir.model.r4.Code
import dev.ohs.fhir.model.r4.FhirDateTime
import dev.ohs.fhir.model.r4.Quantity
import dev.ohs.fhir.model.r4.Questionnaire
import dev.ohs.fhir.model.r4.QuestionnaireResponse
import edu.stanford.myheartcounts.dashboard.HeartScoreComponent
import kotlinx.datetime.toJavaLocalDate
import kotlinx.datetime.toJavaLocalDateTime
import org.grovealliance.core.foundation.TimeProvider
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.util.UUID
import dev.ohs.fhir.model.r4.Boolean as FhirBoolean

/**
 * Maps a completed questionnaire response to the measurements its questionnaire marks for
 * extraction, dated when the response was authored.
 *
 * A question marked for extraction carries the code of its measurement: a fasting blood glucose
 * (LOINC 2339-0, in mg/dL), or a blood pressure panel (LOINC 85354-9) whose systolic (8480-6) and
 * diastolic (8462-4) questions, in mm[Hg], are marked as its components. A marked question left
 * unanswered reports nothing.
 */
interface QuestionnaireMeasurementMapper {

    /**
     * The measurements [response] to [questionnaire] reports. Fails, reporting none of them, when an
     * answer contradicts its measurement: answered in another unit or more than once, or a blood
     * pressure panel answered in part. A marked measurement that cannot be recorded is left out.
     */
    fun mapEntries(
        response: QuestionnaireResponse,
        questionnaire: Questionnaire,
    ): Result<List<HeartScoreEntry>>
}

/**
 * Default [QuestionnaireMeasurementMapper] implementation, dating responses without an authored time
 * at the current time of [timeProvider].
 */
class QuestionnaireMeasurementMapperImpl(
    private val timeProvider: TimeProvider,
) : QuestionnaireMeasurementMapper {

    override fun mapEntries(
        response: QuestionnaireResponse,
        questionnaire: Questionnaire,
    ): Result<List<HeartScoreEntry>> = runCatching {
        val answers = response.item.flatMap { it.withNested() }.groupBy { it.linkId.value }
        val date = response.authored?.value?.let(::instant) ?: timeProvider.nowInstant()
        questionnaire.item
            .flatMap { it.withNested() }
            .filter { it.marking() == MARKING_MEASUREMENT }
            .mapNotNull { item ->
                when (item.loincCode()) {
                    GLUCOSE_CODE -> answers.quantity(linkId = item.linkId.value, unit = GLUCOSE_UNIT)?.let {
                        HeartScoreEntry.Quantity(
                            id = UUID.randomUUID().toString(),
                            date = date,
                            component = HeartScoreComponent.BloodGlucose,
                            value = it,
                        )
                    }
                    BLOOD_PRESSURE_CODE -> bloodPressure(
                        panel = item,
                        answers = answers,
                        date = date,
                    )
                    else -> null
                }
            }
    }

    private fun bloodPressure(
        panel: Questionnaire.Item,
        answers: Map<String?, List<QuestionnaireResponse.Item>>,
        date: Instant,
    ): HeartScoreEntry.Pressure? {
        val components = panel.item
            .filter { it.marking() == MARKING_COMPONENT }
            .associate { it.loincCode() to answers.quantity(linkId = it.linkId.value, unit = PRESSURE_UNIT) }
        val systolic = components[SYSTOLIC_CODE]
        val diastolic = components[DIASTOLIC_CODE]
        if (systolic == null && diastolic == null) return null
        require(systolic != null && diastolic != null) { "The blood pressure panel '${panel.linkId.value}' is answered in part." }
        return HeartScoreEntry.Pressure(
            id = UUID.randomUUID().toString(),
            date = date,
            systolic = systolic,
            diastolic = diastolic,
        )
    }

    private fun Map<String?, List<QuestionnaireResponse.Item>>.quantity(
        linkId: String?,
        unit: String,
    ): Double? {
        val answers = get(linkId).orEmpty().flatMap { it.answer }
        require(answers.size <= 1) { "The question '$linkId' is answered more than once." }
        val quantity = answers.singleOrNull()?.value?.value as? Quantity ?: return null
        val answeredUnit = quantity.code?.value ?: quantity.unit?.value
        require(answeredUnit == unit) { "The question '$linkId' is answered in '$answeredUnit' rather than '$unit'." }
        return quantity.value?.value?.toString()?.toDouble()
    }

    private fun QuestionnaireResponse.Item.withNested(): List<QuestionnaireResponse.Item> =
        listOf(this) + item.flatMap { it.withNested() } + answer.flatMap { answer -> answer.item.flatMap { it.withNested() } }

    private fun Questionnaire.Item.withNested(): List<Questionnaire.Item> =
        listOf(this) + item.flatMap { it.withNested() }

    private fun Questionnaire.Item.marking(): String? =
        when (val value = extension.firstOrNull { it.url == OBSERVATION_EXTRACT_URL }?.value?.value) {
            is FhirBoolean -> if (value.value == true) MARKING_MEASUREMENT else null
            is Code -> value.value
            else -> null
        }

    private fun Questionnaire.Item.loincCode(): String? =
        code.firstOrNull { it.system?.value == LOINC }?.code?.value

    private fun instant(value: FhirDateTime): Instant = when (value) {
        is FhirDateTime.DateTime -> value.dateTime.toJavaLocalDateTime().toInstant(ZoneOffset.of(value.utcOffset.toString()))
        is FhirDateTime.Date -> value.date.toJavaLocalDate().atStartOfDay(timeProvider.currentZone()).toInstant()
        is FhirDateTime.YearMonth -> LocalDate.of(value.value.year, value.value.month.ordinal + 1, 1)
            .atStartOfDay(timeProvider.currentZone())
            .toInstant()
        is FhirDateTime.Year -> LocalDate.of(value.value, 1, 1).atStartOfDay(timeProvider.currentZone()).toInstant()
    }

    private companion object {
        const val OBSERVATION_EXTRACT_URL = "http://hl7.org/fhir/uv/sdc/StructureDefinition/sdc-questionnaire-observationExtract"
        const val MARKING_MEASUREMENT = "measurement"
        const val MARKING_COMPONENT = "component"
        const val LOINC = "http://loinc.org"
        const val GLUCOSE_CODE = "2339-0"
        const val BLOOD_PRESSURE_CODE = "85354-9"
        const val SYSTOLIC_CODE = "8480-6"
        const val DIASTOLIC_CODE = "8462-4"
        const val GLUCOSE_UNIT = "mg/dL"
        const val PRESSURE_UNIT = "mm[Hg]"
    }
}
