//
// This source file is part of the My Heart Counts Android open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package edu.stanford.myheartcounts.consentrenewal

import com.google.common.truth.Truth.assertThat
import edu.stanford.myheartcounts.MHCStrings
import kotlinx.coroutines.test.TestScope
import org.grovealliance.core.foundation.FakeTimeProvider
import org.grovealliance.onboarding.OnboardingLayout
import org.grovealliance.ui.ActionSource
import org.grovealliance.ui.StringResource
import org.junit.Before
import org.junit.Test
import java.time.Instant
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale

class ConsentRenewalMapperTest {

    private val timeProvider = FakeTimeProvider()
    private val actionSink = ActionSource<ConsentRenewalAction> {}.sink<ConsentRenewalAction>()
    private val mapper = ConsentRenewalMapperImpl(timeProvider = timeProvider)

    @Before
    fun setup() {
        timeProvider.setZone(zone = ZoneOffset.UTC)
    }

    @Test
    fun `explains the renewal with the date the consent was last signed`() {
        // when
        val explainer = mapper.map(
            step = ConsentRenewalStep.Explainer,
            input = input(lastSignedDate = SIGNED_AT),
        ) as OnboardingLayout

        // then
        val date = DateTimeFormatter.ofLocalizedDateTime(FormatStyle.MEDIUM, FormatStyle.SHORT)
            .withLocale(Locale.getDefault())
            .withZone(ZoneOffset.UTC)
            .format(SIGNED_AT)
        assertThat(explainer.header?.subtitle).isEqualTo(StringResource(MHCStrings.consent_renewal_message_with_date, date))
    }

    @Test
    fun `explains the renewal without a date when it is unknown`() {
        // when
        val explainer = mapper.map(
            step = ConsentRenewalStep.Explainer,
            input = input(lastSignedDate = null),
        ) as OnboardingLayout

        // then
        assertThat(explainer.header?.subtitle).isEqualTo(StringResource(MHCStrings.consent_renewal_message))
    }

    @Test
    fun `offers no way back from the explainer`() {
        // when
        val appBar = mapper.mapAppBar(
            step = ConsentRenewalStep.Explainer,
            isShareEnabled = false,
            actionSink = actionSink,
        )

        // then
        assertThat(appBar.navigation).isNull()
    }

    private fun input(lastSignedDate: Instant?) = ConsentRenewalInput(
        lastSignedDate = lastSignedDate,
        participantInformation = null,
        onConsent = {},
        scope = TestScope(),
        actionSink = actionSink,
    )

    private companion object {
        val SIGNED_AT: Instant = Instant.parse("2026-01-01T09:41:00Z")
    }
}
