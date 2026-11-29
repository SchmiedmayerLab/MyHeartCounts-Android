//
// This source file is part of the My Heart Counts Android open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package edu.stanford.myheartcounts.study

import ca.uhn.fhir.context.FhirContext
import com.google.common.truth.Truth.assertThat
import edu.stanford.myheartcounts.BuildConfig
import edu.stanford.myheartcounts.dashboard.entry.HeartScoreEntry
import edu.stanford.myheartcounts.dashboard.entry.QuestionnaireMeasurementMapperImpl
import edu.stanford.myheartcounts.standard.consent.MHCConsentDocumentProvider
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.grovealliance.core.time.FakeTimeProvider
import org.grovealliance.markdown.MarkdownBlock
import org.grovealliance.markdown.MarkdownDocument
import org.grovealliance.studydefinition.Component
import org.grovealliance.studydefinition.FileReference
import org.grovealliance.studydefinition.StudyBundle
import org.grovealliance.studydefinition.StudyDefinitionJson
import org.hl7.fhir.r4.model.CodeableConcept
import org.hl7.fhir.r4.model.DecimalType
import org.hl7.fhir.r4.model.Questionnaire
import org.hl7.fhir.r4.model.QuestionnaireResponse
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

    private val imperialBundle: StudyBundle by lazy {
        val imperialArchive = File(GENERATED_ROOT)
            .walkTopDown()
            .firstOrNull { it.isFile && it.name == BuildConfig.STUDY_BUNDLE_ASSET_PATH_IMPERIAL }
            ?: error("No Imperial study bundle under $GENERATED_ROOT — run ./gradlew :myheartcounts:exportStudyBundle")
        val target = File(temporaryFolder.root, imperialArchive.name.removeSuffix(ARCHIVE_SUFFIX))
        imperialArchive.inputStream().use { StudyBundle.unpack(archive = it, bundleDir = target) }
        StudyBundle.open(target)
    }
    private val fhirParser by lazy { FhirContext.forR4().newJsonParser() }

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
    fun `prepares every shipped questionnaire into one the renderer fully supports`() {
        // given
        val locales = listOf(Locale.US, Locale.forLanguageTag("es-US"))
        val fileRefs = bundle.studyDefinition.components
            .filterIsInstance<Component.Questionnaire>()
            .map { it.fileRef }

        // when
        val prepared = fileRefs.flatMap { fileRef ->
            locales.map { locale ->
                val text = requireNotNull(bundle.resolve(fileRef, locale)).readText()
                StudyQuestionnaire.prepare(questionnaire = fhirParser.parseResource(Questionnaire::class.java, text))
            }
        }

        // then
        assertThat(prepared).hasSize(fileRefs.size * locales.size)
        prepared.forEach { questionnaire ->
            assertThat(questionnaire.questionnaire.url).isNotEmpty()
            val items = questionnaire.questionnaire.item.flattened()
            assertThat(items.map { it.type }).doesNotContain(Questionnaire.QuestionnaireItemType.QUANTITY)
            items.forEach { item ->
                item.extension
                    .filter { it.url in StudyQuestionnaire.BOUND_EXTENSION_URLS }
                    .forEach { bound -> assertThat(bound.value.fhirType()).isEqualTo(item.type.toCode()) }
                (item.getExtensionByUrl(ITEM_CONTROL_URL)?.value as? CodeableConcept)?.coding?.forEach { coding ->
                    assertThat(coding.system).isEqualTo(ITEM_CONTROL_SYSTEM)
                    if (coding.code == CHECK_BOX_CODE) assertThat(item.repeats).isTrue()
                }
            }
        }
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
            val questionnaire = StudyQuestionnaire.prepare(questionnaire = fhirParser.parseResource(Questionnaire::class.java, text))
            val rendered = QuestionnaireResponse().apply {
                addItem().setLinkId(HEART_RISK_SYSTOLIC_LINK_ID).addAnswer().setValue(DecimalType(120))
                addItem().setLinkId(HEART_RISK_DIASTOLIC_LINK_ID).addAnswer().setValue(DecimalType(80))
                addItem().setLinkId(HEART_RISK_GLUCOSE_LINK_ID).addAnswer().setValue(DecimalType(95))
            }
            mapper.mapEntries(
                response = questionnaire.responseFor(rendered = rendered),
                questionnaire = questionnaire.questionnaire,
            ).getOrThrow()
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
    fun `extracts the fasting glucose the Imperial HeartRisk survey converts to mg per dL`() {
        // given
        val fileRef = imperialBundle.studyDefinition.components
            .filterIsInstance<Component.Questionnaire>()
            .map { it.fileRef }
            .single { it.filename == HEART_RISK_FILENAME }
        val text = requireNotNull(imperialBundle.resolve(fileRef, Locale.UK)).readText()
        val questionnaire = StudyQuestionnaire.prepare(questionnaire = fhirParser.parseResource(Questionnaire::class.java, text))
        val rendered = QuestionnaireResponse().apply {
            addItem().setLinkId(HEART_RISK_GROUP_LINK_ID).apply {
                addItem().setLinkId(IMPERIAL_GLUCOSE_MMOL_LINK_ID).addAnswer().setValue(DecimalType(5.5))
                addItem().setLinkId(HEART_RISK_GLUCOSE_LINK_ID)
            }
        }
        val mapper = QuestionnaireMeasurementMapperImpl(timeProvider = FakeTimeProvider())

        // when
        val entries = mapper.mapEntries(
            response = questionnaire.responseFor(rendered = rendered),
            questionnaire = questionnaire.questionnaire,
        ).getOrThrow()

        // then
        assertThat(entries.filterIsInstance<HeartScoreEntry.Quantity>().single().value)
            .isWithin(GLUCOSE_TOLERANCE)
            .of(99.0858)
    }

    private fun List<Questionnaire.QuestionnaireItemComponent>.flattened(): List<Questionnaire.QuestionnaireItemComponent> =
        flatMap { listOf(it) + it.item.flattened() }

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
        const val HEART_RISK_FILENAME = "HeartRisk"
        const val HEART_RISK_SYSTOLIC_LINK_ID = "7cec349c-495c-4ef6-834e-cc9708625736"
        const val HEART_RISK_DIASTOLIC_LINK_ID = "b25ac0aa-4528-47dc-951f-97f411ec5cc2"
        const val HEART_RISK_GLUCOSE_LINK_ID = "7309938e-ea24-4e31-8427-82f3a1a44f83"
        const val HEART_RISK_GROUP_LINK_ID = "heart-risk"
        const val IMPERIAL_GLUCOSE_MMOL_LINK_ID = "30f4d33d-b4a1-4a56-9e89-717034b64efa"
        const val GLUCOSE_TOLERANCE = 0.0001
        const val SCHEMA_VERSION_KEY = "schemaVersion"
        const val ITEM_CONTROL_URL = "http://hl7.org/fhir/StructureDefinition/questionnaire-itemControl"
        const val ITEM_CONTROL_SYSTEM = "http://hl7.org/fhir/questionnaire-item-control"
        const val CHECK_BOX_CODE = "check-box"

        /**
         * The oldest revision known to decode. Raise this only alongside a bundle update.
         */
        const val MINIMUM_REVISION = 42L
    }
}
