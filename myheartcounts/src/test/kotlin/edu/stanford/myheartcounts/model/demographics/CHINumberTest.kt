//
// This source file is part of the My Heart Counts Android open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package edu.stanford.myheartcounts.model.demographics

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class CHINumberTest {

    @Test
    fun `accepts a number with a valid checksum and date of birth`() {
        // when
        val number = CHINumber.validating(input = "1506901239")

        // then
        assertThat(number).isEqualTo(CHINumber(stringValue = "1506901239"))
    }

    @Test
    fun `strips spaces and hyphens`() {
        // when
        val number = CHINumber.validating(input = "150690 123-9")

        // then
        assertThat(number).isEqualTo(CHINumber(stringValue = "1506901239"))
    }

    @Test
    fun `accepts the 29th of February whatever the year of birth`() {
        // when
        val isValid = CHINumber.validate(input = "2902001231")

        // then
        assertThat(isValid).isTrue()
    }

    @Test
    fun `rejects a valid checksum whose first digits are no date`() {
        // when
        val isValid = CHINumber.validate(input = "3201900001")

        // then
        assertThat(isValid).isFalse()
    }

    @Test
    fun `rejects a wrong check digit`() {
        // when
        val number = CHINumber.validating(input = "1506901238")

        // then
        assertThat(number).isNull()
    }
}
