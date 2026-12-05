//
// This source file is part of the My Heart Counts Android open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package edu.stanford.myheartcounts.model.demographics

import kotlinx.serialization.Serializable

/**
 * A full UK postcode in its canonical form: upper case, with a single space before the three
 * characters of the inward code, e.g. `SW1A 1AA`.
 */
@Serializable
@JvmInline
value class UKPostcode(val stringValue: String) {

    companion object {
        private const val INWARD_CODE_LENGTH = 3
        private val FORMAT = Regex("[A-Z]{1,2}[0-9][A-Z0-9]?[0-9][A-Z]{2}")
        private const val GIRO_BANK = "GIR0AA"

        /**
         * The postcode [input] in its canonical form, whatever its spacing and case, or `null` when
         * it is not a valid UK postcode.
         */
        fun validating(input: String): UKPostcode? {
            val compact = input.filterNot { it.isWhitespace() }.uppercase()
            if (!FORMAT.matches(compact) && compact != GIRO_BANK) return null
            return UKPostcode(
                stringValue = "${compact.dropLast(INWARD_CODE_LENGTH)} ${compact.takeLast(INWARD_CODE_LENGTH)}",
            )
        }
    }
}
