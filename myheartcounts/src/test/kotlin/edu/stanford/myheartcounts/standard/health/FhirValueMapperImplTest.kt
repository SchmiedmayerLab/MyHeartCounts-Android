//
// This source file is part of the My Heart Counts Android open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package edu.stanford.myheartcounts.standard.health

import com.google.common.truth.Truth.assertThat
import dev.ohs.fhir.model.r4.FhirDateTime
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.UtcOffset
import org.grovealliance.core.foundation.FakeTimeProvider
import org.junit.Before
import org.junit.Test
import java.time.Instant
import java.time.ZoneId

class FhirValueMapperImplTest {
    private val timeProvider = FakeTimeProvider()
    private val mapper = FhirValueMapperImpl(timeProvider = timeProvider)

    @Before
    fun setup() {
        timeProvider.setZone(zone = ZoneId.of("Europe/Zurich"))
    }

    @Test
    fun `a date-time is stated to the second in the device zone`() {
        // when
        val dateTime = mapper.mapDateTime(instant = Instant.parse("2026-01-01T08:00:00.999Z"))

        // then
        assertThat(dateTime.value).isEqualTo(
            FhirDateTime.DateTime(
                dateTime = LocalDateTime(year = 2026, month = 1, day = 1, hour = 9, minute = 0, second = 0),
                utcOffset = UtcOffset(hours = 1),
            ),
        )
    }

    @Test
    fun `an instant keeps its milliseconds in the device zone`() {
        // when
        val instant = mapper.mapInstant(instant = Instant.parse("2026-01-01T08:00:00.123456Z"))

        // then
        assertThat(instant.value).isEqualTo(
            FhirDateTime.DateTime(
                dateTime = LocalDateTime(
                    year = 2026,
                    month = 1,
                    day = 1,
                    hour = 9,
                    minute = 0,
                    second = 0,
                    nanosecond = 123_000_000,
                ),
                utcOffset = UtcOffset(hours = 1),
            ),
        )
    }

    @Test
    fun `a decimal is written with the digits of its shortest representation`() {
        // when
        val decimals = listOf(4_200.0, 0.1 + 0.2, 1.0E-7).map { mapper.mapDecimal(value = it).value.toString() }

        // then
        assertThat(decimals).containsExactly("4200.0", "0.30000000000000004", "1.0E-7").inOrder()
    }
}
