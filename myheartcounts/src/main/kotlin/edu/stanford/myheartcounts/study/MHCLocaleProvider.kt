//
// This source file is part of the My Heart Counts Android open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package edu.stanford.myheartcounts.study

import edu.stanford.myheartcounts.model.StudyVariant
import org.grovealliance.core.foundation.LocaleProvider
import java.util.Locale

/**
 * [LocaleProvider] presenting content in the device's language where the participant's study variant
 * offers content in it, English otherwise, combined with the variant's region. Imperial content is
 * English only. The system locale stays the device's.
 */
class MHCLocaleProvider(
    private val variantProvider: StudyVariantProvider,
) : LocaleProvider {
    override fun getSystemLocale(): Locale = Locale.getDefault()

    override fun getCurrentLocale(): Locale {
        val variant = variantProvider.currentVariant
        val language = getSystemLocale().language.takeIf { it in contentLanguages(variant = variant) }
            ?: FALLBACK_LANGUAGE
        return Locale.Builder()
            .setLanguage(language)
            .setRegion(variant.regionCode)
            .build()
    }

    private fun contentLanguages(variant: StudyVariant): Set<String> = when (variant) {
        StudyVariant.Stanford -> setOf(FALLBACK_LANGUAGE, "es")
        StudyVariant.Imperial -> setOf(FALLBACK_LANGUAGE)
    }

    private companion object {
        const val FALLBACK_LANGUAGE = "en"
    }
}
