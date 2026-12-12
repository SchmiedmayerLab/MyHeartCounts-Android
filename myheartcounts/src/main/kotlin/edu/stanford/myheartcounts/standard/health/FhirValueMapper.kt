//
// This source file is part of the My Heart Counts Android open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package edu.stanford.myheartcounts.standard.health

import dev.ohs.fhir.model.r4.DateTime
import dev.ohs.fhir.model.r4.Decimal
import dev.ohs.fhir.model.r4.FhirDateTime
import dev.ohs.fhir.model.r4.FhirDecimal
import kotlinx.datetime.UtcOffset
import kotlinx.datetime.toKotlinLocalDateTime
import org.grovealliance.core.foundation.TimeProvider
import java.math.BigDecimal
import java.time.Instant
import java.time.temporal.ChronoUnit
import dev.ohs.fhir.model.r4.Instant as FhirInstant

/**
 * Maps the times and numbers of uploaded observations to FHIR values. Times are stated in the
 * device's current zone.
 */
interface FhirValueMapper {

    /**
     * [instant] as a date-time to the second.
     */
    fun mapDateTime(instant: Instant): DateTime

    /**
     * [instant] as an instant to the millisecond.
     */
    fun mapInstant(instant: Instant): FhirInstant

    /**
     * [value] as a decimal, written with the digits of its shortest representation.
     */
    fun mapDecimal(value: Double): Decimal
}

/**
 * Default [FhirValueMapper] implementation, reading the zone from [timeProvider].
 */
class FhirValueMapperImpl(
    private val timeProvider: TimeProvider,
) : FhirValueMapper {

    override fun mapDateTime(instant: Instant): DateTime =
        DateTime(value = dateTime(instant = instant.truncatedTo(ChronoUnit.SECONDS)))

    override fun mapInstant(instant: Instant): FhirInstant =
        FhirInstant(value = dateTime(instant = instant.truncatedTo(ChronoUnit.MILLIS)))

    override fun mapDecimal(value: Double): Decimal =
        Decimal(value = FhirDecimal.fromString(BigDecimal.valueOf(value).toString()))

    private fun dateTime(instant: Instant): FhirDateTime.DateTime {
        val local = instant.atZone(timeProvider.currentZone())
        return FhirDateTime.DateTime(
            dateTime = local.toLocalDateTime().toKotlinLocalDateTime(),
            utcOffset = UtcOffset(seconds = local.offset.totalSeconds),
        )
    }
}
