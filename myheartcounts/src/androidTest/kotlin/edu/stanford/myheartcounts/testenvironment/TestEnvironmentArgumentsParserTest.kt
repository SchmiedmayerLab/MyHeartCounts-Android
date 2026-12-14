//
// This source file is part of the My Heart Counts Android open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package edu.stanford.myheartcounts.testenvironment

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import edu.stanford.myheartcounts.model.StudyVariant
import edu.stanford.myheartcounts.promptedactions.PromptedActionsFilter
import edu.stanford.myheartcounts.standard.MeasurementUnits
import edu.stanford.myheartcounts.study.StudyBundleOrigin
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class TestEnvironmentArgumentsParserTest {

    private val parser = TestEnvironmentArgumentsParser()
    private val base = TestEnvironmentConfig.DISABLED

    @Test
    fun keepsTheBaseWithoutArguments() {
        // when
        val config = parse(arguments = mapOf("class" to "SomeTest"))

        // then
        assertThat(config).isEqualTo(base)
    }

    @Test
    fun readsResetAndTheDefaultParticipant() {
        // when
        val config = parse(arguments = mapOf(TestEnvironmentArgumentsParser.SETUP to "reset,login-and-enroll"))

        // then
        assertThat(config.resetExistingData).isTrue()
        assertThat(config.loginAndEnroll).isEqualTo(TestEnvironmentConfig.Credentials.DEFAULT)
    }

    @Test
    fun readsExplicitCredentialsLowerCasingTheUsername() {
        // when
        val config = parse(arguments = mapOf(TestEnvironmentArgumentsParser.SETUP to "login-and-enroll:Leland@Stanford.edu;pa;ss"))

        // then
        assertThat(config.resetExistingData).isFalse()
        assertThat(config.loginAndEnroll?.username).isEqualTo("leland@stanford.edu")
        assertThat(config.loginAndEnroll?.password).isEqualTo("pa;ss")
    }

    @Test
    fun createsRandomCredentials() {
        // when
        val first = parse(arguments = mapOf(TestEnvironmentArgumentsParser.SETUP to "login-and-enroll:random"))
        val second = parse(arguments = mapOf(TestEnvironmentArgumentsParser.SETUP to "login-and-enroll:random"))

        // then
        assertThat(first.loginAndEnroll?.username).endsWith("@stanford.edu")
        assertThat(first.loginAndEnroll).isNotEqualTo(second.loginAndEnroll)
    }

    @Test
    fun rejectsUnknownSetupOptions() {
        // when
        val result = parser.parse(arguments = mapOf(TestEnvironmentArgumentsParser.SETUP to "reset,wipe"), base = base)

        // then
        assertThat(result.exceptionOrNull()).isInstanceOf(IllegalArgumentException::class.java)
    }

    @Test
    fun rejectsCredentialsWithoutAPassword() {
        // when
        val result = parser.parse(arguments = mapOf(TestEnvironmentArgumentsParser.SETUP to "login-and-enroll:leland"), base = base)

        // then
        assertThat(result.isFailure).isTrue()
    }

    @Test
    fun readsTheStudyVariant() {
        // when
        val config = parse(arguments = mapOf(TestEnvironmentArgumentsParser.STUDY_VARIANT to "imperial"))

        // then
        assertThat(config.studyVariant).isEqualTo(StudyVariant.Imperial)
    }

    @Test
    fun readsTheStudyBundleOrigins() {
        // when
        val origins = listOf(
            "firebase",
            "firebase:imperial",
            "bundledWithApp",
            "https://example.com/b.tar.zst",
            "/data/local/tmp/b.tar.zst",
        ).map { parse(arguments = mapOf(TestEnvironmentArgumentsParser.STUDY_BUNDLE to it)).overrides.studyBundleOrigin }

        // then
        assertThat(origins).containsExactly(
            StudyBundleOrigin.Published,
            StudyBundleOrigin.Published,
            StudyBundleOrigin.Packaged,
            StudyBundleOrigin.Archive(location = "https://example.com/b.tar.zst"),
            StudyBundleOrigin.Archive(location = "/data/local/tmp/b.tar.zst"),
        ).inOrder()
    }

    @Test
    fun rejectsAnUnknownBundleVariantOrLocation() {
        // when
        val badVariant = parser.parse(arguments = mapOf(TestEnvironmentArgumentsParser.STUDY_BUNDLE to "firebase:mars"), base = base)
        val relative = parser.parse(arguments = mapOf(TestEnvironmentArgumentsParser.STUDY_BUNDLE to "bundle.tar.zst"), base = base)

        // then
        assertThat(badVariant.isFailure).isTrue()
        assertThat(relative.isFailure).isTrue()
    }

    @Test
    fun readsTheUnitOverrides() {
        // when
        val config = parse(
            arguments = mapOf(
                TestEnvironmentArgumentsParser.HEIGHT_UNIT to "feet",
                TestEnvironmentArgumentsParser.WEIGHT_UNIT to "kg",
            ),
        )

        // then
        assertThat(config.overrides.heightUnit).isEqualTo(MeasurementUnits.Height.FeetAndInches)
        assertThat(config.overrides.weightUnit).isEqualTo(MeasurementUnits.Weight.Kilograms)
    }

    @Test
    fun readsNoneAsNoUnitOverride() {
        // when
        val config = parse(arguments = mapOf(TestEnvironmentArgumentsParser.HEIGHT_UNIT to "none"))

        // then
        assertThat(config.overrides.heightUnit).isNull()
    }

    @Test
    fun readsThePromptedActionsFilters() {
        // when
        val filters = listOf("none", "none=", "only=", "only=demographics,email-verification", "except=demographics")
            .map { parse(arguments = mapOf(TestEnvironmentArgumentsParser.PROMPTED_ACTIONS_FILTER to it)).overrides.promptedActionsFilter }

        // then
        assertThat(filters).containsExactly(
            PromptedActionsFilter.None,
            PromptedActionsFilter.None,
            PromptedActionsFilter.Only(ids = emptySet()),
            PromptedActionsFilter.Only(ids = setOf("demographics", "email-verification")),
            PromptedActionsFilter.Except(ids = setOf("demographics")),
        ).inOrder()
    }

    @Test
    fun rejectsAMalformedPromptedActionsFilter() {
        // when
        val result = parser.parse(arguments = mapOf(TestEnvironmentArgumentsParser.PROMPTED_ACTIONS_FILTER to "demographics"), base = base)

        // then
        assertThat(result.isFailure).isTrue()
    }

    @Test
    fun readsWhetherToSupplyDemographics() {
        // when
        val off = parse(arguments = mapOf(TestEnvironmentArgumentsParser.SUPPLY_DEMOGRAPHICS to "no"))
        val on = parse(arguments = mapOf(TestEnvironmentArgumentsParser.SUPPLY_DEMOGRAPHICS to ""))

        // then
        assertThat(off.supplyDemographics).isFalse()
        assertThat(on.supplyDemographics).isTrue()
    }

    @Test
    fun readsTheConsentVersionAndRejectsOthers() {
        // when
        val config = parse(arguments = mapOf(TestEnvironmentArgumentsParser.CONSENT_VERSION to "1.2.0"))
        val invalid = parser.parse(arguments = mapOf(TestEnvironmentArgumentsParser.CONSENT_VERSION to "latest"), base = base)

        // then
        assertThat(config.lastSignedConsentVersion).isEqualTo("1.2.0")
        assertThat(invalid.isFailure).isTrue()
    }

    private fun parse(arguments: Map<String, String>) = parser.parse(arguments = arguments, base = base).getOrThrow()
}
