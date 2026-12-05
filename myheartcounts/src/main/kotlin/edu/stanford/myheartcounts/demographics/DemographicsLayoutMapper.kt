//
// This source file is part of the My Heart Counts Android open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package edu.stanford.myheartcounts.demographics

import androidx.annotation.StringRes
import edu.stanford.myheartcounts.MHCStrings
import edu.stanford.myheartcounts.demographics.ui.DemographicsDatePicker
import edu.stanford.myheartcounts.demographics.ui.DemographicsLayout
import edu.stanford.myheartcounts.demographics.ui.DemographicsMenu
import edu.stanford.myheartcounts.demographics.ui.HealthImportCard
import edu.stanford.myheartcounts.model.demographics.RaceEthnicity
import edu.stanford.myheartcounts.ui.choice.MonthYearPicker
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import org.grovealliance.ui.ActionSink
import org.grovealliance.ui.GroveScaffoldState
import org.grovealliance.ui.GroveSectionList
import org.grovealliance.ui.StringResource
import org.grovealliance.ui.groveSectionList

/**
 * Builds the [DemographicsLayout].
 */
interface DemographicsLayoutMapper {

    /**
     * Maps [input] into the layout of its region's questions. Its rows follow
     * [DemographicsLayoutInput.response] and [DemographicsLayoutInput.completion], so the result
     * stays valid as the answers change.
     */
    fun map(input: DemographicsLayoutInput): DemographicsLayout
}

/**
 * What the [DemographicsLayout] is built from.
 *
 * @param region the regional form asked
 * @param response the participant's answers; every row follows it
 * @param completion whether each question is answered and needs to be; every row follows it
 * @param menu the menu of answers currently open, if any; it opens on the row of its question
 * @param datePicker the date picker currently open, if any
 * @param monthYearPicker the month and year picker currently open, if any
 * @param scaffoldState presents the sheets opened from the layout
 * @param scope the scope the rows follow [response] and [completion] in
 * @param actionSink receives every interaction
 */
data class DemographicsLayoutInput(
    val region: DemographicsRegion,
    val response: StateFlow<DemographicsResponse>,
    val completion: StateFlow<Map<DemographicsField, DemographicsCompletion>>,
    val menu: StateFlow<DemographicsMenu?>,
    val datePicker: StateFlow<DemographicsDatePicker?>,
    val monthYearPicker: StateFlow<MonthYearPicker?>,
    val scaffoldState: GroveScaffoldState,
    val scope: CoroutineScope,
    val actionSink: ActionSink<DemographicsAction>,
)

/**
 * Default [DemographicsLayoutMapper] implementation, reading answers in the wording of [catalog] and
 * [answerMapper] and asking the questions [rules] select.
 */
class DemographicsLayoutMapperImpl(
    private val catalog: DemographicsCatalog,
    private val optionIdMapper: DemographicsOptionIdMapper,
    private val answerMapper: DemographicsAnswerMapper,
    private val measurementMapper: DemographicsMeasurementMapper,
    private val rules: DemographicsRules,
) : DemographicsLayoutMapper {

    override fun map(input: DemographicsLayoutInput) = DemographicsLayout(
        sections = sections(input = input),
        datePicker = input.datePicker,
        scaffoldState = input.scaffoldState,
    )

    private fun sections(input: DemographicsLayoutInput): StateFlow<GroveSectionList> {
        val questions = listOf(
            "personal" to personal(input = input),
            "body" to body(input = input),
            "origin" to origin(input = input),
            "conditions" to conditions(input = input),
            "us-background" to usBackground(input = input),
            "uk-background" to ukBackground(input = input),
            "nhs" to nhs(input = input),
            "activity" to activity(input = input),
            "referral" to referral(input = input),
        )

        fun sectionList(fields: List<DemographicsField>) = groveSectionList {
            section(key = HEALTH_IMPORT_KEY) {
                content(
                    key = HEALTH_IMPORT_KEY,
                    content = HealthImportCard(
                        title = StringResource(MHCStrings.demographics_health_import_title),
                        description = StringResource(MHCStrings.demographics_health_import_description),
                        onClick = { input.actionSink.push(DemographicsAction.HealthImportSelected) },
                    ),
                )
            }
            questions.forEach { (key, rows) ->
                section(key = key) {
                    card(key = QUESTIONS_KEY) {
                        rows.filter { it.field in fields }.forEach {
                            row(
                                key = it.field.name,
                                content = it,
                            )
                        }
                    }
                }
            }
        }

        return input.response
            .map { response ->
                rules.fields(
                    region = input.region,
                    response = response,
                )
            }
            .distinctUntilChanged()
            .map { fields -> sectionList(fields = fields) }
            .stateIn(
                scope = input.scope,
                started = SharingStarted.Eagerly,
                initialValue = sectionList(
                    fields = rules.fields(
                        region = input.region,
                        response = input.response.value,
                    ),
                ),
            )
    }

    private fun personal(input: DemographicsLayoutInput) = listOf(
        row(
            field = DemographicsField.DateOfBirth,
            answer = { it.dateOfBirth?.let(answerMapper::mapText) },
            label = StringResource(MHCStrings.demographics_field_dateofbirth),
            accessory = DemographicsLayout.Accessory.None,
            input = input,
        ),
        row(
            field = DemographicsField.GenderIdentity,
            answer = { it.genderIdentity?.let(answerMapper::mapText) },
            label = StringResource(MHCStrings.demographics_field_genderidentity),
            accessory = DemographicsLayout.Accessory.Menu,
            input = input,
        ),
        row(
            field = DemographicsField.SexAtBirth,
            answer = { it.biologicalSexAtBirth?.let(answerMapper::mapText) },
            label = StringResource(MHCStrings.demographics_label_sex_at_birth),
            accessory = DemographicsLayout.Accessory.Menu,
            input = input,
        ),
        row(
            field = DemographicsField.BloodType,
            answer = { it.bloodType?.let(answerMapper::mapText) },
            label = StringResource(MHCStrings.demographics_field_bloodtype),
            accessory = DemographicsLayout.Accessory.Menu,
            input = input,
        ),
    )

    private fun body(input: DemographicsLayoutInput) = listOf(
        row(
            field = DemographicsField.Height,
            answer = { it.heightInCm?.let(measurementMapper::mapHeightText) },
            label = StringResource(MHCStrings.demographics_field_height),
            accessory = DemographicsLayout.Accessory.None,
            input = input,
        ),
        row(
            field = DemographicsField.Weight,
            answer = { it.weightInKg?.let(measurementMapper::mapWeightText) },
            label = StringResource(MHCStrings.demographics_field_weight),
            accessory = DemographicsLayout.Accessory.None,
            input = input,
        ),
    )

    private fun origin(input: DemographicsLayoutInput) = listOf(
        row(
            field = DemographicsField.RaceEthnicity,
            answer = { it.raceEthnicity?.let(::raceEthnicityText) },
            label = StringResource(MHCStrings.demographics_field_raceethnicity),
            unanswered = MHCStrings.demographics_value_no_selection,
            accessory = DemographicsLayout.Accessory.Disclosure,
            input = input,
        ),
        row(
            field = DemographicsField.LatinoStatus,
            answer = { response ->
                response.latinoStatus?.let {
                    optionText(
                        field = DemographicsField.LatinoStatus,
                        id = optionIdMapper.mapId(value = it),
                    )
                }
            },
            label = StringResource(MHCStrings.demographics_label_latino_status),
            unanswered = MHCStrings.demographics_value_not_set,
            accessory = DemographicsLayout.Accessory.Disclosure,
            input = input,
        ),
        row(
            field = DemographicsField.UKEthnicity,
            answer = { response ->
                response.ethnicityUK?.let {
                    optionText(
                        field = DemographicsField.UKEthnicity,
                        id = optionIdMapper.mapId(value = it),
                    )
                }
            },
            label = StringResource(MHCStrings.demographics_field_ukethnicity),
            unanswered = MHCStrings.demographics_value_not_set,
            accessory = DemographicsLayout.Accessory.Disclosure,
            input = input,
        ),
    )

    private fun conditions(input: DemographicsLayoutInput) = listOf(
        row(
            field = DemographicsField.Comorbidities,
            answer = { it.comorbidities?.let(answerMapper::mapText) },
            label = catalog.title(field = DemographicsField.Comorbidities),
            unanswered = MHCStrings.demographics_value_not_set,
            accessory = DemographicsLayout.Accessory.Disclosure,
            input = input,
        ),
    )

    private fun activity(input: DemographicsLayoutInput) = listOf(
        row(
            field = DemographicsField.StageOfChange,
            answer = { response ->
                response.stageOfChange?.let {
                    optionText(
                        field = DemographicsField.StageOfChange,
                        id = optionIdMapper.mapId(value = it),
                    )
                }
            },
            label = catalog.title(field = DemographicsField.StageOfChange),
            unanswered = MHCStrings.demographics_value_no_selection,
            accessory = DemographicsLayout.Accessory.Disclosure,
            input = input,
        ),
    )

    private fun referral(input: DemographicsLayoutInput) = listOf(
        row(
            field = DemographicsField.ReferralSource,
            answer = { response ->
                response.referralSource?.let { optionText(field = DemographicsField.ReferralSource, id = it) }
            },
            label = StringResource(MHCStrings.demographics_label_referral_source),
            unanswered = MHCStrings.demographics_value_not_set,
            accessory = DemographicsLayout.Accessory.Disclosure,
            input = input,
        ),
    )

    private fun usBackground(input: DemographicsLayoutInput) = listOf(
        row(
            field = DemographicsField.USRegion,
            answer = { it.usRegion?.let(answerMapper::mapText) },
            label = StringResource(MHCStrings.demographics_label_us_region),
            unanswered = MHCStrings.demographics_value_no_selection,
            accessory = DemographicsLayout.Accessory.Disclosure,
            input = input,
        ),
        row(
            field = DemographicsField.USEducation,
            answer = { response ->
                response.educationUS?.let {
                    optionText(
                        field = DemographicsField.USEducation,
                        id = optionIdMapper.mapId(value = it),
                    )
                }
            },
            label = StringResource(MHCStrings.demographics_label_education),
            unanswered = MHCStrings.demographics_value_not_set,
            accessory = DemographicsLayout.Accessory.Disclosure,
            input = input,
        ),
        row(
            field = DemographicsField.USIncome,
            answer = { response ->
                response.householdIncomeUS?.let {
                    optionText(
                        field = DemographicsField.USIncome,
                        id = optionIdMapper.mapId(value = it),
                    )
                }
            },
            label = StringResource(MHCStrings.demographics_label_income),
            unanswered = MHCStrings.demographics_value_not_set,
            accessory = DemographicsLayout.Accessory.Disclosure,
            input = input,
        ),
    )

    private fun ukBackground(input: DemographicsLayoutInput) = listOf(
        row(
            field = DemographicsField.UKRegion,
            answer = { it.ukRegion?.let(answerMapper::mapText) },
            label = StringResource(MHCStrings.demographics_label_uk_region),
            unanswered = MHCStrings.demographics_value_not_set,
            accessory = DemographicsLayout.Accessory.Disclosure,
            input = input,
        ),
        row(
            field = DemographicsField.UKPostcode,
            answer = { response ->
                response.ukPostcode?.stringValue?.takeIf { it.isNotEmpty() }?.let { StringResource(it) }
            },
            label = StringResource(MHCStrings.demographics_field_ukpostcode),
            unanswered = MHCStrings.demographics_value_not_set,
            accessory = DemographicsLayout.Accessory.None,
            input = input,
        ),
        row(
            field = DemographicsField.UKEducation,
            answer = { response ->
                response.educationUK?.let {
                    optionText(
                        field = DemographicsField.UKEducation,
                        id = optionIdMapper.mapId(value = it),
                    )
                }
            },
            label = StringResource(MHCStrings.demographics_label_education),
            unanswered = MHCStrings.demographics_value_not_set,
            accessory = DemographicsLayout.Accessory.Disclosure,
            input = input,
        ),
        row(
            field = DemographicsField.UKIncome,
            answer = { response ->
                response.householdIncomeUK?.let {
                    optionText(
                        field = DemographicsField.UKIncome,
                        id = optionIdMapper.mapId(value = it),
                    )
                }
            },
            label = StringResource(MHCStrings.demographics_label_income),
            unanswered = MHCStrings.demographics_value_not_set,
            accessory = DemographicsLayout.Accessory.Disclosure,
            input = input,
        ),
    )

    private fun nhs(input: DemographicsLayoutInput) = listOf(
        row(
            field = DemographicsField.NHSNumber,
            answer = { response ->
                response.nhsNumber?.stringValue?.takeIf { it.isNotEmpty() }?.let { StringResource(it) }
            },
            label = StringResource(MHCStrings.demographics_field_nhsnumber),
            unanswered = MHCStrings.demographics_value_not_set,
            accessory = DemographicsLayout.Accessory.None,
            input = input,
        ),
        row(
            field = DemographicsField.CHINumber,
            answer = { response ->
                response.chiNumber?.stringValue?.takeIf { it.isNotEmpty() }?.let { StringResource(it) }
            },
            label = StringResource(MHCStrings.demographics_field_chinumber),
            unanswered = MHCStrings.demographics_value_not_set,
            accessory = DemographicsLayout.Accessory.None,
            input = input,
        ),
    )

    private fun row(
        field: DemographicsField,
        answer: (DemographicsResponse) -> StringResource?,
        label: StringResource,
        accessory: DemographicsLayout.Accessory,
        input: DemographicsLayoutInput,
        @StringRes unanswered: Int = MHCStrings.demographics_value_empty,
    ): DemographicsLayout.Row {
        fun value(
            response: DemographicsResponse,
            completion: Map<DemographicsField, DemographicsCompletion>,
        ) = DemographicsLayout.Value(
            text = answer(response) ?: StringResource(unanswered),
            isOptional = completion[field]?.isRequired == false,
        )

        return DemographicsLayout.Row(
            field = field,
            label = label,
            value = combine(input.response, input.completion) { response, completion ->
                value(
                    response = response,
                    completion = completion,
                )
            }.stateIn(
                scope = input.scope,
                started = SharingStarted.Eagerly,
                initialValue = value(
                    response = input.response.value,
                    completion = input.completion.value,
                ),
            ),
            menu = input.menu
                .map { menu -> menu?.takeIf { it.field == field } }
                .stateIn(
                    scope = input.scope,
                    started = SharingStarted.Eagerly,
                    initialValue = input.menu.value?.takeIf { it.field == field },
                ),
            accessory = accessory,
            onClick = { input.actionSink.push(DemographicsAction.QuestionSelected(field = field)) },
        )
    }

    private fun optionText(field: DemographicsField, id: String) =
        catalog.options(field).firstOrNull { it.id == id }?.title
            ?: StringResource(MHCStrings.demographics_value_not_set)

    private fun raceEthnicityText(race: RaceEthnicity) =
        if (RaceEthnicity.PREFER_NOT_TO_STATE in race) {
            optionText(
                field = DemographicsField.RaceEthnicity,
                id = RaceEthnicity.PREFER_NOT_TO_STATE.rawValue.toString(),
            )
        } else {
            StringResource(MHCStrings.demographics_value_selected_count, race.rawValue.countOneBits())
        }

    private companion object {
        const val HEALTH_IMPORT_KEY = "health-import"
        const val QUESTIONS_KEY = "questions"
    }
}
