//
// This source file is part of the My Heart Counts Android open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package edu.stanford.myheartcounts.study

import com.google.common.truth.Truth.assertThat
import edu.stanford.myheartcounts.model.StudyVariant
import org.junit.After
import org.junit.Test
import java.util.Locale

class MHCLocaleProviderTest {

    private val defaultLocale: Locale = Locale.getDefault()
    private val variantProvider = FakeStudyVariantProvider()
    private val provider = MHCLocaleProvider(variantProvider = variantProvider)

    @After
    fun tearDown() {
        Locale.setDefault(defaultLocale)
    }

    @Test
    fun `resolves content in the device language and the variant's region`() {
        // given
        Locale.setDefault(Locale.forLanguageTag("es-MX"))
        variantProvider.select(variant = StudyVariant.Stanford)

        // when
        val locale = provider.getCurrentLocale()

        // then
        assertThat(locale).isEqualTo(Locale.forLanguageTag("es-US"))
    }

    @Test
    fun `resolves Imperial content in British English whatever the device language`() {
        // given
        Locale.setDefault(Locale.forLanguageTag("es-US"))
        variantProvider.select(variant = StudyVariant.Imperial)

        // when
        val locale = provider.getCurrentLocale()

        // then
        assertThat(locale).isEqualTo(Locale.UK)
    }

    @Test
    fun `resolves content in English when the study offers none in the device language`() {
        // given
        Locale.setDefault(Locale.GERMANY)

        // when
        val locale = provider.getCurrentLocale()

        // then
        assertThat(locale).isEqualTo(Locale.US)
    }

    @Test
    fun `keeps the device locale as the system locale`() {
        // given
        Locale.setDefault(Locale.GERMANY)
        variantProvider.select(variant = StudyVariant.Imperial)

        // when
        val locale = provider.getSystemLocale()

        // then
        assertThat(locale).isEqualTo(Locale.GERMANY)
    }
}
