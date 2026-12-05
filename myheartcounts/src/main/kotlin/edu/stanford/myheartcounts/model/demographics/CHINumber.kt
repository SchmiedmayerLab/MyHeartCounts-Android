//
// This source file is part of the My Heart Counts Android open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package edu.stanford.myheartcounts.model.demographics

import kotlinx.serialization.Serializable
import java.time.DateTimeException
import java.time.LocalDate

/**
 * A 10-digit Community Health Index number, the health service number issued in Scotland.
 */
@Serializable
@JvmInline
value class CHINumber(val stringValue: String) {

    companion object {
        /**
         * A leap year, so that every day and month a CHI number can begin with exists in it; the
         * number encodes only the last two digits of the year of birth.
         */
        private const val ANY_LEAP_YEAR = 2000
        private const val DAY_END = 2
        private const val MONTH_END = 4

        /**
         * Creates a [CHINumber] from [input] (spaces/dashes stripped) only if it passes [validate].
         */
        fun validating(input: String): CHINumber? {
            val normalized = input.filterNot { it == ' ' || it == '-' }
            return if (validate(normalized)) CHINumber(normalized) else null
        }

        /**
         * Validates a CHI number: the [NHSNumber] checksum, and a date of birth in its first six
         * digits (DDMMYY) that exists.
         */
        fun validate(input: String): Boolean {
            val normalized = input.filterNot { it == ' ' || it == '-' }
            if (!NHSNumber.validate(normalized)) return false
            val day = normalized.substring(0, DAY_END).toInt()
            val month = normalized.substring(DAY_END, MONTH_END).toInt()
            return try {
                LocalDate.of(ANY_LEAP_YEAR, month, day)
                true
            } catch (_: DateTimeException) {
                false
            }
        }
    }
}
