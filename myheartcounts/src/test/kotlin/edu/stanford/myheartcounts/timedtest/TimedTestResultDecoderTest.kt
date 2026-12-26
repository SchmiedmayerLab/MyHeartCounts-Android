//
// This source file is part of the My Heart Counts Android open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package edu.stanford.myheartcounts.timedtest

import com.google.common.truth.Truth.assertThat
import edu.stanford.myheartcounts.healthstats.HealthStatsFixtures.fields
import org.junit.Test
import java.time.Instant
import java.util.UUID

class TimedTestResultDecoderTest {

    private val decoder = TimedTestResultDecoderImpl()

    @Test
    fun `reads a result from another platform`() {
        // when
        val result = decoder.decode(data = observation())

        // then
        assertThat(result).isEqualTo(
            TimedTestResultFixtures.create(
                id = UUID.fromString(OBSERVATION_ID),
                start = Instant.parse("2026-01-01T09:00:00Z"),
                steps = 624,
                distanceInMeters = 842.0,
                distanceMethod = null,
            ),
        )
    }

    @Test
    fun `reads older results without unit codes`() {
        // given
        val data = observation(
            steps = """{"value":624,"unit":"count","system":"http://loinc.org","code":"55423-8"}""",
            distance = """{"value":842,"unit":"m","system":"http://loinc.org","code":"55430-3"}""",
            duration = """{"value":6,"unit":"min","system":"http://loinc.org","code":"55411-3"}""",
        )

        // when
        val result = decoder.decode(data = data)

        // then
        assertThat(result?.steps).isEqualTo(624)
        assertThat(result?.distanceInMeters).isEqualTo(842.0)
        assertThat(result?.test).isEqualTo(TimedTestResultFixtures.sixMinuteWalk)
    }

    @Test
    fun `leaves out incomplete and invalid results`() {
        // given
        val invalid = listOf(
            observation(status = "preliminary"),
            observation(panel = "12345-6"),
            observation(end = "2026-01-01T10:00:00+01:00"),
            observation(activity = "LA11837-4"),
            observation(steps = """{"value":624.5,"system":"http://unitsofmeasure.org","code":"{steps}"}"""),
            observation(distance = """{"value":-1,"system":"http://unitsofmeasure.org","code":"m"}"""),
            observation(distance = """{"value":842,"system":"http://unitsofmeasure.org","code":"km"}"""),
            observation(duration = """{"value":0,"system":"http://unitsofmeasure.org","code":"min"}"""),
        )

        // when
        val results = invalid.map { decoder.decode(data = it) }

        // then
        assertThat(results.filterNotNull()).isEmpty()
    }

    @Suppress("LongParameterList")
    private fun observation(
        status: String = "final",
        panel: String = "55413-9",
        end: String = "2026-01-01T10:06:00+01:00",
        steps: String = """{"value":624,"unit":"steps","system":"http://unitsofmeasure.org","code":"{steps}"}""",
        distance: String = """{"value":842,"unit":"m","system":"http://unitsofmeasure.org","code":"m"}""",
        duration: String = """{"value":6,"unit":"min","system":"http://unitsofmeasure.org","code":"min"}""",
        activity: String = "LA11834-1",
    ): Map<String, Any?> = fields(
        json = """
            {"resourceType":"Observation","id":"$OBSERVATION_ID","status":"$status",
             "code":{"coding":[{"system":"http://loinc.org","code":"62619-2"},{"system":"http://loinc.org","code":"$panel"}]},
             "effectivePeriod":{"start":"2026-01-01T10:00:00+01:00","end":"$end"},
             "component":[
               {"code":{"coding":[{"system":"http://loinc.org","code":"55423-8"}]},"valueQuantity":$steps},
               {"code":{"coding":[{"system":"http://loinc.org","code":"55430-3"}]},"valueQuantity":$distance},
               {"code":{"coding":[{"system":"http://loinc.org","code":"55411-3"}]},"valueQuantity":$duration},
               {"code":{"coding":[{"system":"http://loinc.org","code":"73985-4"}]},
                "valueCodeableConcept":{"coding":[{"system":"http://loinc.org","code":"$activity"}]}}]}
        """.trimIndent(),
    )

    private companion object {
        const val OBSERVATION_ID = "0D4B1A6E-6E0B-4E52-9C39-3B5A7B0F8D11"
    }
}
