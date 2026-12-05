//
// This source file is part of the My Heart Counts Android open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package edu.stanford.myheartcounts.model.demographics

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class UKPostcodeTest {

    @Test
    fun `writes a postcode in upper case with one space before the inward code`() {
        // when
        val postcode = UKPostcode.validating(input = " sw1a1aa ")

        // then
        assertThat(postcode).isEqualTo(UKPostcode(stringValue = "SW1A 1AA"))
    }

    @Test
    fun `accepts every outward code length`() {
        // when
        val postcodes = listOf("M1 1AE", "B33 8TH", "CR2 6XH", "DN55 1PT", "W1A 0AX", "EC1A 1BB")
            .map { UKPostcode.validating(input = it)?.stringValue }

        // then
        assertThat(postcodes).containsExactly("M1 1AE", "B33 8TH", "CR2 6XH", "DN55 1PT", "W1A 0AX", "EC1A 1BB")
            .inOrder()
    }

    @Test
    fun `accepts the Girobank postcode`() {
        // when
        val postcode = UKPostcode.validating(input = "GIR 0AA")

        // then
        assertThat(postcode).isEqualTo(UKPostcode(stringValue = "GIR 0AA"))
    }

    @Test
    fun `rejects text that is no UK postcode`() {
        // when
        val postcodes = listOf("", "SW1A", "12345", "SW1A 1A", "1SW 1AA").map { UKPostcode.validating(input = it) }

        // then
        assertThat(postcodes).containsExactly(null, null, null, null, null)
    }
}
