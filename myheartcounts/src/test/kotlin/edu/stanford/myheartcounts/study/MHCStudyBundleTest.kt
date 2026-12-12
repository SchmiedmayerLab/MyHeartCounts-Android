//
// This source file is part of the My Heart Counts Android open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package edu.stanford.myheartcounts.study

import com.google.common.truth.Truth.assertThat
import dev.ohs.fhir.model.r4.Quantity
import dev.ohs.fhir.model.r4.Questionnaire
import dev.ohs.fhir.model.r4.QuestionnaireResponse
import edu.stanford.myheartcounts.BuildConfig
import edu.stanford.myheartcounts.dashboard.entry.HeartScoreEntry
import edu.stanford.myheartcounts.dashboard.entry.QuestionnaireMeasurementMapperImpl
import edu.stanford.myheartcounts.standard.consent.MHCConsentDocumentProvider
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.grovealliance.core.foundation.FakeTimeProvider
import org.grovealliance.markdown.MarkdownBlock
import org.grovealliance.markdown.MarkdownDocument
import org.grovealliance.questionnaire.QuestionnaireIssue
import org.grovealliance.questionnaire.QuestionnaireValidator
import org.grovealliance.questionnaire.fixtures.QuantityFixtures
import org.grovealliance.questionnaire.fixtures.QuestionnaireResponseFixtures
import org.grovealliance.questionnaire.fixtures.QuestionnaireResponseItemFixtures
import org.grovealliance.studydefinition.Component
import org.grovealliance.studydefinition.FileReference
import org.grovealliance.studydefinition.StudyBundle
import org.grovealliance.studydefinition.StudyDefinitionJson
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.util.Locale

class MHCStudyBundleTest {

    @get:Rule
    val temporaryFolder = TemporaryFolder()

    private val archive: File = File(GENERATED_ROOT)
        .walkTopDown()
        .firstOrNull { it.isFile && it.name == BuildConfig.STUDY_BUNDLE_ASSET_PATH_STANFORD }
        ?: error("No study bundle under $GENERATED_ROOT — run ./gradlew :myheartcounts:exportStudyBundle")

    private val bundleDir: File by lazy {
        val target = File(temporaryFolder.root, archive.name.removeSuffix(ARCHIVE_SUFFIX))
        archive.inputStream().use { StudyBundle.unpack(archive = it, bundleDir = target) }
    }

    private val bundle: StudyBundle by lazy { StudyBundle.open(bundleDir) }

    private val imperialBundleDir: File by lazy {
        val imperialArchive = File(GENERATED_ROOT)
            .walkTopDown()
            .firstOrNull { it.isFile && it.name == BuildConfig.STUDY_BUNDLE_ASSET_PATH_IMPERIAL }
            ?: error("No Imperial study bundle under $GENERATED_ROOT — run ./gradlew :myheartcounts:exportStudyBundle")
        val target = File(temporaryFolder.root, imperialArchive.name.removeSuffix(ARCHIVE_SUFFIX))
        imperialArchive.inputStream().use { StudyBundle.unpack(archive = it, bundleDir = target) }
        target
    }

    private val imperialBundle: StudyBundle by lazy { StudyBundle.open(imperialBundleDir) }

    private val consentFiles = listOf(
        StudyBundleFiles.Consent.PARTICIPANT_INFORMATION,
        StudyBundleFiles.Consent.PRIVACY_NOTICE,
    )

    private val questionnaireFiles = listOf(
        StudyBundleFiles.Questionnaire.DIET,
        StudyBundleFiles.Questionnaire.WHO5,
        StudyBundleFiles.Questionnaire.NICOTINE_EXPOSURE,
    )

    private val explainerFiles = listOf(
        StudyBundleFiles.HeartHealthExplainer.SCORE,
        StudyBundleFiles.HeartHealthExplainer.EXERCISE_MINUTES,
        StudyBundleFiles.HeartHealthExplainer.STEP_COUNT,
        StudyBundleFiles.HeartHealthExplainer.SLEEP,
        StudyBundleFiles.HeartHealthExplainer.DIET_SCORE,
        StudyBundleFiles.HeartHealthExplainer.MENTAL_WELLBEING,
        StudyBundleFiles.HeartHealthExplainer.BLOOD_PRESSURE,
        StudyBundleFiles.HeartHealthExplainer.BLOOD_LIPIDS,
        StudyBundleFiles.HeartHealthExplainer.BLOOD_GLUCOSE,
        StudyBundleFiles.HeartHealthExplainer.BMI,
        StudyBundleFiles.HeartHealthExplainer.NICOTINE_EXPOSURE,
    )

    @Test
    fun `decodes the shipped bundle`() {
        // given
        val definition = bundle.studyDefinition

        // then
        assertThat(definition.studyRevision.toLong()).isAtLeast(MINIMUM_REVISION)
        assertThat(definition.components).isNotEmpty()
        assertThat(definition.componentSchedules).isNotEmpty()
    }

    @Test
    fun `exports the schema version the definition model decodes`() {
        // when
        val schemaVersion = Json.parseToJsonElement(File(bundleDir, DEFINITION_FILENAME).readText())
            .jsonObject[SCHEMA_VERSION_KEY]
            ?.jsonPrimitive
            ?.content

        // then
        assertThat(schemaVersion).isEqualTo(StudyDefinitionJson.SCHEMA_VERSION)
    }

    @Test
    fun `resolves every file the definition references`() {
        // when
        val unresolved = referencedFiles().filter { ref ->
            bundle.resolve(ref, Locale.US)?.exists() != true
        }

        // then
        assertThat(unresolved).isEmpty()
    }

    @Test
    fun `every scheduled component exists in the definition`() {
        // when
        val definition = bundle.studyDefinition
        val danglingComponentIds = definition.componentSchedules
            .map { it.componentId }
            .filter { definition.component(it) == null }

        // then
        assertThat(danglingComponentIds).isEmpty()
    }

    @Test
    fun `resolves the consent text for the participant's locale`() {
        // when
        val english = bundle.consentText(Locale.US)
        val spanish = bundle.consentText(Locale.forLanguageTag("es-US"))

        // then
        assertThat(english).contains("CONSENT TO BE PART OF A RESEARCH STUDY")
        assertThat(spanish).contains("FORMULARIO DE CONSENTIMIENTO DE STANFORD")
    }

    @Test
    fun `falls back to the default localization for an unsupported locale`() {
        // when
        val japanese = bundle.consentText(Locale.JAPAN)

        // then
        assertThat(japanese).isEqualTo(bundle.consentText(Locale.US))
    }

    @Test
    fun `declares the consent elements mirrored onto the account in every localization`() {
        // given
        val locales = listOf(Locale.US, Locale.forLanguageTag("es-US"))

        // when
        val elementIds = locales.map { locale ->
            consentElementIds(text = requireNotNull(bundle.consentText(locale = locale)))
        }

        // then
        elementIds.forEach { ids ->
            assertThat(ids).containsAtLeast(
                MHCConsentDocumentProvider.ID_FUTURE_STUDIES,
                MHCConsentDocumentProvider.ID_TRIAL_OPT_IN,
                MHCConsentDocumentProvider.ID_TRIAL_YES,
            )
        }
    }

    @Test
    fun `every questionnaire the Stanford bundle ships can be shown and answered`() {
        // when
        val issues = shippedQuestionnaireIssues(bundleDir = bundleDir)

        // then
        assertThat(issues.keys).containsAtLeastElementsIn(
            questionnaireFileNames(
                studyBundle = bundle,
                locale = Locale.US,
            ),
        )
        assertThat(issues.filterValues { it.isNotEmpty() }).isEmpty()
    }

    @Test
    fun `every questionnaire the Imperial bundle ships can be shown and answered`() {
        // when
        val issues = shippedQuestionnaireIssues(bundleDir = imperialBundleDir)

        // then
        assertThat(issues.keys).containsAtLeastElementsIn(
            questionnaireFileNames(
                studyBundle = imperialBundle,
                locale = Locale.UK,
            ),
        )
        assertThat(issues.filterValues { it.isNotEmpty() }).isEmpty()
    }

    @Test
    fun `extracts the blood pressure and fasting glucose the shipped HeartRisk survey marks`() {
        // given
        val fileRef = bundle.studyDefinition.components
            .filterIsInstance<Component.Questionnaire>()
            .map { it.fileRef }
            .single { it.filename == HEART_RISK_FILENAME }
        val mapper = QuestionnaireMeasurementMapperImpl(timeProvider = FakeTimeProvider())

        // when
        val entries = listOf(Locale.US, Locale.forLanguageTag("es-US")).map { locale ->
            val text = requireNotNull(bundle.resolve(fileRef, locale)).readText()
            val questionnaire = questionnaire(json = text)
            val response = heartRiskResponse(
                systolic = quantity(value = 120.0, code = PRESSURE_UNIT),
                diastolic = quantity(value = 80.0, code = PRESSURE_UNIT),
                glucose = quantity(value = 95.0, code = GLUCOSE_UNIT),
            )
            mapper.mapEntries(response = response, questionnaire = questionnaire).getOrThrow()
        }

        // then
        entries.forEach { extracted ->
            val pressure = extracted.filterIsInstance<HeartScoreEntry.Pressure>().single()
            assertThat(pressure.systolic).isEqualTo(120.0)
            assertThat(pressure.diastolic).isEqualTo(80.0)
            assertThat(extracted.filterIsInstance<HeartScoreEntry.Quantity>().single().value).isEqualTo(95.0)
        }
    }

    @Test
    fun `resolves every named file of the Stanford bundle except the step count explainer, which no bundle ships`() {
        // when
        val unresolved = (questionnaireFiles + explainerFiles).filter { ref ->
            bundle.resolve(ref, Locale.US)?.exists() != true
        }

        // then
        assertThat(unresolved).containsExactly(StudyBundleFiles.HeartHealthExplainer.STEP_COUNT)
    }

    @Test
    fun `resolves every named file of the Imperial bundle except the step count explainer, which no bundle ships`() {
        // when
        val unresolved = (consentFiles + questionnaireFiles + explainerFiles).filter { ref ->
            imperialBundle.resolve(ref, Locale.UK)?.exists() != true
        }

        // then
        assertThat(unresolved).containsExactly(StudyBundleFiles.HeartHealthExplainer.STEP_COUNT)
    }

    @Test
    fun `resolves every file the Imperial definition references in British English`() {
        // when
        val unresolved = referencedFiles(bundle = imperialBundle).filter { ref ->
            imperialBundle.resolve(ref, Locale.UK)?.exists() != true
        }

        // then
        assertThat(unresolved).isEmpty()
    }

    @Test
    fun `serves the Imperial consent in British English`() {
        // when
        val consent = imperialBundle.consentText(Locale.UK)

        // then
        assertThat(consent).contains("Informed eConsent Form")
        assertThat(consent).isNotEqualTo(bundle.consentText(Locale.US))
    }

    @Test
    fun `extracts the fasting glucose in mg per dL the Imperial HeartRisk survey calculates`() {
        // given
        val fileRef = imperialBundle.studyDefinition.components
            .filterIsInstance<Component.Questionnaire>()
            .map { it.fileRef }
            .single { it.filename == HEART_RISK_FILENAME }
        val text = requireNotNull(imperialBundle.resolve(fileRef, Locale.UK)).readText()
        val questionnaire = questionnaire(json = text)
        val response = QuestionnaireResponseFixtures.create(
            items = listOf(
                QuestionnaireResponseItemFixtures.create(
                    linkId = HEART_RISK_GROUP_LINK_ID,
                    items = listOf(
                        answered(linkId = IMPERIAL_GLUCOSE_MMOL_LINK_ID, quantity = quantity(value = 5.5, code = "mmol/L")),
                        answered(linkId = HEART_RISK_GLUCOSE_LINK_ID, quantity = quantity(value = 99.0858, code = GLUCOSE_UNIT)),
                    ),
                ),
            ),
        )
        val mapper = QuestionnaireMeasurementMapperImpl(timeProvider = FakeTimeProvider())

        // when
        val entries = mapper.mapEntries(response = response, questionnaire = questionnaire).getOrThrow()

        // then
        assertThat(entries.filterIsInstance<HeartScoreEntry.Quantity>().single().value)
            .isWithin(GLUCOSE_TOLERANCE)
            .of(99.0858)
    }

    @Test
    fun `the shipped HeartRisk survey accepts both blood pressures and a fasting glucose in every language`() {
        // given
        val validator = QuestionnaireValidator.create()
        val response = heartRiskResponse(
            systolic = quantity(value = 120.0, code = PRESSURE_UNIT),
            diastolic = quantity(value = 80.0, code = PRESSURE_UNIT),
            glucose = quantity(value = 95.0, code = GLUCOSE_UNIT),
        )

        // when
        val issues = listOf(Locale.US, Locale.forLanguageTag("es-US")).map { locale ->
            validator.validate(heartRisk(studyBundle = bundle, locale = locale), response).issues
        }

        // then
        assertThat(issues).containsExactly(emptyList<QuestionnaireIssue>(), emptyList<QuestionnaireIssue>())
    }

    @Test
    fun `the shipped HeartRisk survey refuses one blood pressure without the other`() {
        // given
        val response = heartRiskResponse(
            systolic = quantity(value = 120.0, code = PRESSURE_UNIT),
            diastolic = null,
            glucose = null,
        )

        // when
        val validation = QuestionnaireValidator.create().validate(heartRisk(studyBundle = bundle, locale = Locale.US), response)

        // then
        assertThat(validation.issues).isNotEmpty()
        assertThat(validation.issues.map { it.kind }.distinct()).containsExactly(QuestionnaireIssue.Kind.ANSWER)
        assertThat(validation.issues.mapNotNull { it.linkId }).contains(HEART_RISK_SYSTOLIC_LINK_ID)
    }

    @Test
    fun `the Imperial HeartRisk survey calculates the fasting glucose in mg per dL from mmol per L`() {
        // given
        val response = QuestionnaireResponseFixtures.create(
            items = listOf(answered(linkId = IMPERIAL_GLUCOSE_MMOL_LINK_ID, quantity = quantity(value = 5.5, code = "mmol/L"))),
        )

        // when
        val validation = QuestionnaireValidator.create().validate(heartRisk(studyBundle = imperialBundle, locale = Locale.UK), response)

        // then
        assertThat(validation.issues).isEmpty()
        val glucose = requireNotNull(validation.response).item
            .firstNotNullOfOrNull { answerOf(item = it, linkId = HEART_RISK_GLUCOSE_LINK_ID) }
        assertThat((glucose as Quantity).value?.value.toString().toDouble()).isWithin(GLUCOSE_TOLERANCE).of(99.0858)
    }

    private fun shippedQuestionnaireIssues(bundleDir: File): Map<String, List<QuestionnaireIssue>> {
        val validator = QuestionnaireValidator.create()
        return File(bundleDir, QUESTIONNAIRE_DIRECTORY)
            .listFiles { file -> file.isFile && file.extension == JSON_EXTENSION }
            .orEmpty()
            .sortedBy { it.name }
            .associate { file ->
                file.name to validator.validate(questionnaire(json = file.readText())).issues
            }
    }

    private fun questionnaireFileNames(
        studyBundle: StudyBundle,
        locale: Locale,
    ): List<String> = studyBundle.studyDefinition.components
        .filterIsInstance<Component.Questionnaire>()
        .map { requireNotNull(studyBundle.resolve(it.fileRef, locale)).name }

    private fun heartRisk(
        studyBundle: StudyBundle,
        locale: Locale,
    ): Questionnaire {
        val fileRef = studyBundle.studyDefinition.components
            .filterIsInstance<Component.Questionnaire>()
            .map { it.fileRef }
            .single { it.filename == HEART_RISK_FILENAME }
        return questionnaire(json = requireNotNull(studyBundle.resolve(fileRef, locale)).readText())
    }

    private fun heartRiskResponse(
        systolic: Quantity?,
        diastolic: Quantity?,
        glucose: Quantity?,
    ): QuestionnaireResponse = QuestionnaireResponseFixtures.create(
        items = listOf(
            HEART_RISK_SYSTOLIC_LINK_ID to systolic,
            HEART_RISK_DIASTOLIC_LINK_ID to diastolic,
            HEART_RISK_GLUCOSE_LINK_ID to glucose,
        ).mapNotNull { (linkId, value) -> value?.let { answered(linkId = linkId, quantity = it) } },
    )

    private fun answered(
        linkId: String,
        quantity: Quantity,
    ): QuestionnaireResponse.Item = QuestionnaireResponseItemFixtures.create(
        linkId = linkId,
        answers = listOf(quantity),
    )

    private fun answerOf(
        item: QuestionnaireResponse.Item,
        linkId: String,
    ): Any? = if (item.linkId.value == linkId) {
        item.answer.firstOrNull()?.value?.value
    } else {
        (item.item + item.answer.flatMap { it.item }).firstNotNullOfOrNull { answerOf(item = it, linkId = linkId) }
    }

    private fun questionnaire(json: String): Questionnaire = Json.decodeFromString(Questionnaire.serializer(), json)

    private fun quantity(value: Double, code: String): Quantity = QuantityFixtures.create(
        value = value,
        system = "http://unitsofmeasure.org",
        code = code,
    )

    /**
     * The ids of every consent element in [text], including options nested inside selects.
     */
    private fun consentElementIds(text: String): Set<String> {
        val document = MarkdownDocument.process(
            text = text,
            customElementNames = MHCConsentDocumentProvider.CONSENT_ELEMENT_NAMES,
        )
        return document.blocks
            .filterIsInstance<MarkdownBlock.Element>()
            .flatMap { element ->
                listOf(element) + element.content
                    .filterIsInstance<MarkdownBlock.Element.Content.Element>()
                    .map { it.element }
            }
            .mapNotNull { it.id }
            .toSet()
    }

    /**
     * Every file the definition points at, across its metadata and components.
     */
    private fun referencedFiles(bundle: StudyBundle = this.bundle): List<FileReference> {
        val definition = bundle.studyDefinition
        return listOfNotNull(definition.metadata.consentFileRef) +
            definition.components.mapNotNull { component ->
                when (component) {
                    is Component.Informational -> component.fileRef
                    is Component.Questionnaire -> component.fileRef
                    is Component.HealthDataCollection,
                    is Component.TimedWalkingTest,
                    is Component.CustomActiveTask,
                    -> null
                }
            }
    }

    private companion object {
        /**
         * Root the build exports the bundle archive beneath, relative to the module directory.
         */
        const val GENERATED_ROOT = "build/generated"
        const val ARCHIVE_SUFFIX = ".tar.zst"
        const val DEFINITION_FILENAME = "definition.json"
        const val QUESTIONNAIRE_DIRECTORY = "questionnaire"
        const val JSON_EXTENSION = "json"
        const val HEART_RISK_FILENAME = "HeartRisk"
        const val HEART_RISK_SYSTOLIC_LINK_ID = "7cec349c-495c-4ef6-834e-cc9708625736"
        const val HEART_RISK_DIASTOLIC_LINK_ID = "b25ac0aa-4528-47dc-951f-97f411ec5cc2"
        const val HEART_RISK_GLUCOSE_LINK_ID = "7309938e-ea24-4e31-8427-82f3a1a44f83"
        const val HEART_RISK_GROUP_LINK_ID = "heart-risk"
        const val IMPERIAL_GLUCOSE_MMOL_LINK_ID = "30f4d33d-b4a1-4a56-9e89-717034b64efa"
        const val GLUCOSE_TOLERANCE = 0.0001
        const val SCHEMA_VERSION_KEY = "schemaVersion"
        const val PRESSURE_UNIT = "mm[Hg]"
        const val GLUCOSE_UNIT = "mg/dL"

        /**
         * The oldest revision known to decode. Raise this only alongside a bundle update.
         */
        const val MINIMUM_REVISION = 42L
    }
}
