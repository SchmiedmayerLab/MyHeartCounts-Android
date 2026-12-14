//
// This source file is part of the My Heart Counts Android open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package edu.stanford.myheartcounts.testenvironment

import edu.stanford.myheartcounts.model.StudyVariant
import edu.stanford.myheartcounts.promptedactions.PromptedActionsFilter
import edu.stanford.myheartcounts.standard.MeasurementUnits
import edu.stanford.myheartcounts.study.StudyBundleOrigin

/**
 * Reads a [TestEnvironmentConfig] from instrumentation arguments
 * (`-e <key> <value>`, or `-Pandroid.testInstrumentationRunnerArguments.<key>=<value>` with Gradle).
 *
 * | Key | Values |
 * |---|---|
 * | `setupTestEnvironment` | comma-separated `reset` and `login-and-enroll`, the latter optionally `:random` or `:<email>;<password>` |
 * | `studyVariant` | `stanford`, `imperial` |
 * | `studyBundle` | `firebase`, `bundledWithApp` (each optionally `:<variant>`, which is ignored), an `http(s)` URL or an absolute path |
 * | `heightInputUnitOverride` | `none`, `cm`, `feet` |
 * | `weightInputUnitOverride` | `none`, `kg`, `lbs` |
 * | `prompted-actions-filter` | `none`, `only=<id>,<id>`, `except=<id>,<id>` |
 * | `supplyDemographicsWhenCreatingTestAccount` | `true`, `false` (also `yes`/`no`, `y`/`n`, `1`/`0`; empty is `true`) |
 * | `overrideLastSignedConsentVersion` | a version such as `1.2.0` |
 *
 * Keys that are absent keep the base configuration's value; other keys are ignored.
 */
class TestEnvironmentArgumentsParser {

    /**
     * [base] with the values of the [arguments] that are present. Fails with an
     * [IllegalArgumentException] naming the first value that cannot be read.
     */
    fun parse(
        arguments: Map<String, String>,
        base: TestEnvironmentConfig,
    ): Result<TestEnvironmentConfig> = runCatching {
        var config = base
        arguments[SETUP]?.let { value ->
            val parts = value.split(",").map(String::trim).filter(String::isNotEmpty)
            val invalid = parts.filterNot { it == RESET || it.startsWith(LOGIN_AND_ENROLL) }
            require(invalid.isEmpty()) { "Invalid $SETUP options $invalid; expected $RESET and $LOGIN_AND_ENROLL." }
            config = config.copy(
                resetExistingData = RESET in parts,
                loginAndEnroll = parts.firstOrNull { it.startsWith(LOGIN_AND_ENROLL) }?.let(::credentials),
            )
        }
        arguments[STUDY_VARIANT]?.let { config = config.copy(studyVariant = variant(value = it)) }
        arguments[STUDY_BUNDLE]?.let { value ->
            config = config.copy(overrides = config.overrides.copy(studyBundleOrigin = studyBundleOrigin(value = value)))
        }
        arguments[HEIGHT_UNIT]?.let { value ->
            config = config.copy(overrides = config.overrides.copy(heightUnit = heightUnit(value = value)))
        }
        arguments[WEIGHT_UNIT]?.let { value ->
            config = config.copy(overrides = config.overrides.copy(weightUnit = weightUnit(value = value)))
        }
        arguments[PROMPTED_ACTIONS_FILTER]?.let { value ->
            config = config.copy(overrides = config.overrides.copy(promptedActionsFilter = promptedActionsFilter(value = value)))
        }
        arguments[SUPPLY_DEMOGRAPHICS]?.let { config = config.copy(supplyDemographics = boolean(key = SUPPLY_DEMOGRAPHICS, value = it)) }
        arguments[CONSENT_VERSION]?.let { value ->
            require(VERSION.matches(value)) { "Invalid $CONSENT_VERSION '$value'; expected a version such as 1.2.0." }
            config = config.copy(lastSignedConsentVersion = value)
        }
        config
    }

    private fun credentials(part: String): TestEnvironmentConfig.Credentials {
        val specification = part.removePrefix(LOGIN_AND_ENROLL)
        if (specification.isEmpty()) return TestEnvironmentConfig.Credentials.DEFAULT
        require(specification.startsWith(":")) { "Invalid $SETUP option '$part'." }
        val value = specification.drop(1)
        if (value == RANDOM) return TestEnvironmentConfig.Credentials.random()
        val separator = value.indexOf(';')
        require(separator > 0) { "Invalid credentials in '$part'; expected <email>;<password>." }
        return TestEnvironmentConfig.Credentials(
            username = value.substring(0, separator),
            password = value.substring(separator + 1),
        )
    }

    private fun variant(value: String): StudyVariant =
        requireNotNull(VARIANTS[value]) { "Invalid study variant '$value'; expected one of ${VARIANTS.keys}." }

    private fun studyBundleOrigin(value: String): StudyBundleOrigin {
        val source = value.substringBefore(":")
        if (source == FIREBASE || source == BUNDLED) {
            if (":" in value) variant(value = value.substringAfter(":"))
            return if (source == FIREBASE) StudyBundleOrigin.Published else StudyBundleOrigin.Packaged
        }
        require(value.startsWith("http://") || value.startsWith("https://") || value.startsWith("/")) {
            "Invalid study bundle '$value'; expected $FIREBASE, $BUNDLED, an http(s) URL or an absolute path."
        }
        return StudyBundleOrigin.Archive(location = value)
    }

    private fun heightUnit(value: String): MeasurementUnits.Height? = when (value) {
        "", NONE -> null
        "cm" -> MeasurementUnits.Height.Centimetres
        "feet" -> MeasurementUnits.Height.FeetAndInches
        else -> throw IllegalArgumentException("Invalid $HEIGHT_UNIT '$value'; expected none, cm or feet.")
    }

    private fun weightUnit(value: String): MeasurementUnits.Weight? = when (value) {
        "", NONE -> null
        "kg" -> MeasurementUnits.Weight.Kilograms
        "lbs" -> MeasurementUnits.Weight.Pounds
        else -> throw IllegalArgumentException("Invalid $WEIGHT_UNIT '$value'; expected none, kg or lbs.")
    }

    private fun promptedActionsFilter(value: String): PromptedActionsFilter {
        if (value == NONE) return PromptedActionsFilter.None
        val parts = value.split("=")
        require(parts.size == 2) { "Invalid $PROMPTED_ACTIONS_FILTER '$value'; expected <specifier>=<id1,id2,...>." }
        val ids = parts[1].split(",").filter(String::isNotEmpty).toSet()
        return when {
            parts[0] == NONE && ids.isEmpty() -> PromptedActionsFilter.None
            parts[0] == "only" -> PromptedActionsFilter.Only(ids = ids)
            parts[0] == "except" -> PromptedActionsFilter.Except(ids = ids)
            else -> throw IllegalArgumentException("Invalid $PROMPTED_ACTIONS_FILTER '$value'.")
        }
    }

    private fun boolean(key: String, value: String): Boolean = when (value.lowercase()) {
        "", "true", "yes", "y", "1" -> true
        "false", "no", "n", "0" -> false
        else -> throw IllegalArgumentException("Invalid $key '$value'; expected true or false.")
    }

    companion object {
        const val SETUP = "setupTestEnvironment"
        const val STUDY_VARIANT = "studyVariant"
        const val STUDY_BUNDLE = "studyBundle"
        const val HEIGHT_UNIT = "heightInputUnitOverride"
        const val WEIGHT_UNIT = "weightInputUnitOverride"
        const val PROMPTED_ACTIONS_FILTER = "prompted-actions-filter"
        const val SUPPLY_DEMOGRAPHICS = "supplyDemographicsWhenCreatingTestAccount"
        const val CONSENT_VERSION = "overrideLastSignedConsentVersion"

        private const val RESET = "reset"
        private const val LOGIN_AND_ENROLL = "login-and-enroll"
        private const val RANDOM = "random"
        private const val FIREBASE = "firebase"
        private const val BUNDLED = "bundledWithApp"
        private const val NONE = "none"
        private val VERSION = Regex("""\d+(\.\d+){0,2}""")
        private val VARIANTS = mapOf(
            "stanford" to StudyVariant.Stanford,
            "imperial" to StudyVariant.Imperial,
        )
    }
}
