//
// This source file is part of the My Heart Counts Android open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package edu.stanford.myheartcounts.consentrenewal

import com.google.common.truth.Truth.assertThat
import edu.stanford.myheartcounts.account.LastSignedConsentVersionKey
import edu.stanford.myheartcounts.featureflag.FakeFeatureFlags
import edu.stanford.myheartcounts.featureflag.FeatureFlag
import edu.stanford.myheartcounts.model.StudyVariant
import edu.stanford.myheartcounts.onboarding.OnboardingCompletionImpl
import edu.stanford.myheartcounts.standard.consent.ConsentRenewalRequirement
import edu.stanford.myheartcounts.standard.consent.FakeConsentSigning
import edu.stanford.myheartcounts.study.FakeMHCStudyBundleProvider
import edu.stanford.myheartcounts.study.FakeStudyVariantProvider
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.grovealliance.account.AccountDetails
import org.grovealliance.account.FakeAccount
import org.grovealliance.core.foundation.FakeLocaleProvider
import org.grovealliance.core.lifecycle.AppLifecycle
import org.grovealliance.foundation.SemanticVersion
import org.grovealliance.storage.local.InMemoryKeyValueStorage
import org.grovealliance.studydefinition.fixtures.StudyBundleFixtures
import org.junit.Before
import org.junit.Test
import java.util.Locale

@OptIn(ExperimentalCoroutinesApi::class)
class ConsentRenewalProviderTest {

    private val studyBundleProvider = FakeMHCStudyBundleProvider()
    private val account = FakeAccount()
    private val signing = FakeConsentSigning()
    private val onboardingCompletion = OnboardingCompletionImpl(storage = InMemoryKeyValueStorage())
    private val featureFlags = FakeFeatureFlags()
    private val variantProvider = FakeStudyVariantProvider()
    private val localeProvider = FakeLocaleProvider()
    private val appLifecycleState = MutableStateFlow(AppLifecycle.State.FOREGROUND)

    @Before
    fun setup() {
        studyBundleProvider.setBundle(bundle = Result.success(StudyBundleFixtures.exampleBundle()))
        onboardingCompletion.markComplete()
        signIn(signedVersion = SIGNED_VERSION)
        signing.setRenewalRequirement(requirement = outdated(version = NEW_VERSION))
    }

    @Test
    fun `asks for an outdated consent once onboarding is complete`() = runTest {
        // when
        val provider = configuredProvider()

        // then
        assertThat(provider.currentPendingRenewal).isEqualTo(NEW_VERSION)
    }

    @Test
    fun `asks for nothing before onboarding is complete`() = runTest {
        // given
        onboardingCompletion.reset()

        // when
        val provider = configuredProvider()

        // then
        assertThat(provider.currentPendingRenewal).isNull()
    }

    @Test
    fun `asks as soon as onboarding is completed`() = runTest {
        // given
        onboardingCompletion.reset()
        val provider = configuredProvider()

        // when
        onboardingCompletion.markComplete()
        runCurrent()

        // then
        assertThat(provider.currentPendingRenewal).isEqualTo(NEW_VERSION)
    }

    @Test
    fun `asks for nothing before the app comes to the foreground`() = runTest {
        // given
        appLifecycleState.value = AppLifecycle.State.BACKGROUND

        // when
        val provider = configuredProvider()

        // then
        assertThat(provider.currentPendingRenewal).isNull()
    }

    @Test
    fun `asks for nothing when the signed version is current`() = runTest {
        // given
        signing.setRenewalRequirement(requirement = ConsentRenewalRequirement.NotRequired)

        // when
        val provider = configuredProvider()

        // then
        assertThat(provider.currentPendingRenewal).isNull()
    }

    @Test
    fun `asks a participant who never signed while the switch is on`() = runTest {
        // given
        signing.setRenewalRequirement(requirement = neverSigned())

        // when
        val provider = configuredProvider()

        // then
        assertThat(provider.currentPendingRenewal).isEqualTo(NEW_VERSION)
    }

    @Test
    fun `does not ask a participant who never signed while the switch is off`() = runTest {
        // given
        signing.setRenewalRequirement(requirement = neverSigned())
        featureFlags.setEnabled(
            flag = FeatureFlag.ConsentRenewalIfNeverSigned,
            enabled = false,
        )

        // when
        val provider = configuredProvider()

        // then
        assertThat(provider.currentPendingRenewal).isNull()
    }

    @Test
    fun `keeps the pending renewal while the requirement cannot be determined`() = runTest {
        // given
        val provider = configuredProvider()
        signing.setRenewalRequirement(requirement = ConsentRenewalRequirement.Undetermined)

        // when
        signIn(signedVersion = "0.0.2")
        runCurrent()

        // then
        assertThat(provider.currentPendingRenewal).isEqualTo(NEW_VERSION)
    }

    @Test
    fun `clears the pending renewal on sign-out`() = runTest {
        // given
        val provider = configuredProvider()

        // when
        account.removeUserDetails()
        runCurrent()

        // then
        assertThat(provider.currentPendingRenewal).isNull()
    }

    @Test
    fun `asks for a newer version once a refreshed bundle carries it`() = runTest {
        // given
        val provider = configuredProvider()
        signing.setRenewalRequirement(requirement = outdated(version = NEWER_VERSION))

        // when
        studyBundleProvider.setBundle(bundle = Result.success(StudyBundleFixtures.exampleBundle()))
        runCurrent()

        // then
        assertThat(provider.currentPendingRenewal).isEqualTo(NEWER_VERSION)
    }

    @Test
    fun `clears the pending renewal when the content locale changes, before the bundle loads`() = runTest {
        // given
        val provider = configuredProvider()
        signing.setRenewalRequirement(requirement = ConsentRenewalRequirement.Undetermined)

        // when
        localeProvider.setCurrentLocale(locale = Locale.forLanguageTag("es-US"))
        variantProvider.select(variant = StudyVariant.Imperial)
        returnToForeground()

        // then
        assertThat(provider.currentPendingRenewal).isNull()
    }

    @Test
    fun `stops asking for a version once it is marked signed, until the account confirms it`() = runTest {
        // given
        val provider = configuredProvider()

        // when
        provider.markSigned(version = NEW_VERSION)
        returnToForeground()

        // then
        assertThat(provider.currentPendingRenewal).isNull()
    }

    @Test
    fun `forgets a version marked signed once the account has recorded it`() = runTest {
        // given
        val provider = configuredProvider()
        provider.markSigned(version = NEW_VERSION)
        signIn(signedVersion = NEW_VERSION)
        runCurrent()

        // when
        signIn(signedVersion = SIGNED_VERSION)
        runCurrent()

        // then
        assertThat(provider.currentPendingRenewal).isEqualTo(NEW_VERSION)
    }

    private fun TestScope.configuredProvider(): ConsentRenewalProviderImpl {
        val provider = ConsentRenewalProviderImpl(
            studyBundleProvider = studyBundleProvider,
            account = account,
            signing = signing,
            onboardingCompletion = onboardingCompletion,
            featureFlags = featureFlags,
            variantProvider = variantProvider,
            localeProvider = localeProvider,
            appLifecycleState = appLifecycleState,
            scope = backgroundScope,
        )
        provider.configure()
        runCurrent()
        return provider
    }

    private fun TestScope.returnToForeground() {
        appLifecycleState.value = AppLifecycle.State.BACKGROUND
        runCurrent()
        appLifecycleState.value = AppLifecycle.State.FOREGROUND
        runCurrent()
    }

    private fun signIn(signedVersion: String?) {
        account.supplyUserDetails(
            details = AccountDetails().apply {
                signedVersion?.let { this[LastSignedConsentVersionKey::class] = it }
            },
        )
    }

    private fun outdated(version: String) = ConsentRenewalRequirement.Required(
        reason = ConsentRenewalRequirement.Reason.OutdatedVersion,
        version = requireNotNull(SemanticVersion(version)),
    )

    private fun neverSigned() = ConsentRenewalRequirement.Required(
        reason = ConsentRenewalRequirement.Reason.NeverSigned,
        version = requireNotNull(SemanticVersion(NEW_VERSION)),
    )

    private companion object {
        const val SIGNED_VERSION = "0.1.0"
        const val NEW_VERSION = "0.2.0"
        const val NEWER_VERSION = "1.0.0"
    }
}
