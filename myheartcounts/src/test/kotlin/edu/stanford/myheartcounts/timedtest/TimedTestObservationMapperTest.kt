//
// This source file is part of the My Heart Counts Android open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package edu.stanford.myheartcounts.timedtest

import com.google.common.truth.Truth.assertThat
import dev.ohs.fhir.model.r4.CodeableConcept
import dev.ohs.fhir.model.r4.Observation
import edu.stanford.myheartcounts.healthstats.HealthStatsFixtures.fields
import edu.stanford.myheartcounts.standard.health.FhirValueMapperImpl
import kotlinx.serialization.json.Json
import org.grovealliance.core.foundation.FakeTimeProvider
import org.grovealliance.studydefinition.fixtures.TimedWalkingTestConfigurationFixtures
import org.junit.Assert.assertThrows
import org.junit.Test
import java.time.Duration

class TimedTestObservationMapperTest {

    private val timeProvider = FakeTimeProvider()
    private val mapper = TimedTestObservationMapperImpl(
        timeProvider = timeProvider,
        fhirValueMapper = FhirValueMapperImpl(timeProvider = timeProvider),
    )
    private val decoder = TimedTestResultDecoderImpl()

    @Test
    fun `stores a six-minute walk with its protocol and distance`() {
        // when
        val observation = mapper.map(result = TimedTestResultFixtures.create())

        // then
        assertThat(observation.code.coding.map { it.code?.value }).containsExactly("62619-2", "55413-9").inOrder()
        assertThat(observation.component.map { it.code.firstCode() })
            .containsExactly("64098-7", "55423-8", "55430-3", "55411-3", "73985-4")
            .inOrder()
    }

    @Test
    fun `stores a run without the six-minute walk codes`() {
        // when
        val observation = mapper.map(result = TimedTestResultFixtures.create(test = TimedTestResultFixtures.twelveMinuteRun))

        // then
        assertThat(observation.code.coding.map { it.code?.value }).containsExactly("55413-9")
        assertThat(observation.component.map { it.code.firstCode() })
            .containsExactly("55423-8", "55430-3", "55411-3", "73985-4")
            .inOrder()
    }

    @Test
    fun `stores measurements with unit codes`() {
        // when
        val quantities = mapper.map(result = TimedTestResultFixtures.create()).component
            .mapNotNull { (it.value as? Observation.Component.Value.Quantity)?.value }

        // then
        assertThat(quantities.map { it.system?.value }.toSet()).containsExactly("http://unitsofmeasure.org")
        assertThat(quantities.map { it.code?.value }).containsExactly("m", "{steps}", "m", "min").inOrder()
    }

    @Test
    fun `a stored result reads back unchanged`() {
        // given
        val results = listOf(
            TimedTestResultFixtures.create(),
            TimedTestResultFixtures.create(
                test = TimedTestResultFixtures.twelveMinuteRun,
                distanceMethod = TimedTestDistanceMethod.Gps,
            ),
            TimedTestResultFixtures.create(distanceMethod = null),
        )

        // when
        val decoded = results.map { decoder.decode(data = stored(observation = mapper.map(result = it))) }

        // then
        assertThat(decoded).containsExactlyElementsIn(results).inOrder()
    }

    @Test
    fun `refuses invalid results`() {
        // given
        val start = TimedTestResultFixtures.create().start
        val invalid = listOf(
            TimedTestResultFixtures.create(end = start),
            TimedTestResultFixtures.create(
                test = TimedWalkingTestConfigurationFixtures.create(duration = Duration.ZERO),
                end = start.plusSeconds(1),
            ),
            TimedTestResultFixtures.create(steps = -1),
            TimedTestResultFixtures.create(distanceInMeters = -1.0),
            TimedTestResultFixtures.create(distanceInMeters = Double.NaN),
        )

        // then
        invalid.forEach { result ->
            assertThrows(IllegalArgumentException::class.java) { mapper.map(result = result) }
        }
    }

    private fun stored(observation: Observation): Map<String, Any?> =
        fields(json = Json.encodeToString(Observation.serializer(), observation))

    private fun CodeableConcept.firstCode(): String? = coding.first().code?.value
}
