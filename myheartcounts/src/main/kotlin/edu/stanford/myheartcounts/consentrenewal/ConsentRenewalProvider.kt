//
// This source file is part of the My Heart Counts Android open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package edu.stanford.myheartcounts.consentrenewal

import edu.stanford.myheartcounts.account.lastSignedConsentVersion
import edu.stanford.myheartcounts.featureflag.FeatureFlag
import edu.stanford.myheartcounts.featureflag.FeatureFlags
import edu.stanford.myheartcounts.model.StudyVariant
import edu.stanford.myheartcounts.onboarding.OnboardingCompletion
import edu.stanford.myheartcounts.standard.consent.ConsentRenewalRequirement
import edu.stanford.myheartcounts.standard.consent.MHCConsentSigning
import edu.stanford.myheartcounts.study.MHCStudyBundleProvider
import edu.stanford.myheartcounts.study.StudyVariantProvider
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.grovealliance.account.Account
import org.grovealliance.account.isAnonymousUser
import org.grovealliance.account.isIncomplete
import org.grovealliance.core.Module
import org.grovealliance.core.foundation.LocaleProvider
import org.grovealliance.core.lifecycle.AppLifecycle
import org.grovealliance.studydefinition.StudyBundle
import java.util.Locale

/**
 * Decides when a participant who completed onboarding has to sign the study's consent document
 * again, because the study bundle in use carries a newer version than the one they last signed.
 */
interface ConsentRenewalProvider : Module {

    /**
     * The consent version the participant has to sign, or null while no renewal is needed or it
     * cannot be determined yet.
     */
    val pendingRenewal: StateFlow<String?>

    /**
     * The current value of [pendingRenewal].
     */
    val currentPendingRenewal: String?

    /**
     * Records that the participant just signed [version], so it is no longer pending, and is not
     * asked for again before their account reflects it.
     */
    fun markSigned(version: String)
}

/**
 * Default [ConsentRenewalProvider] implementation, re-evaluating on [scope] whenever the study bundle
 * or the participant's consent fields change, when onboarding is completed or reset, and whenever
 * [appLifecycleState] turns to the foreground. Nothing is evaluated before the app first comes to the foreground.
 *
 * A change of the study variant or of the content locale first clears the pending renewal, as
 * regional consent documents can share a version number. While the requirement cannot be
 * determined, the pending renewal is kept as it is.
 */
@Suppress("detekt:LongParameterList")
class ConsentRenewalProviderImpl(
    private val studyBundleProvider: MHCStudyBundleProvider,
    private val account: Account,
    private val signing: MHCConsentSigning,
    private val onboardingCompletion: OnboardingCompletion,
    private val featureFlags: FeatureFlags,
    private val variantProvider: StudyVariantProvider,
    private val localeProvider: LocaleProvider,
    private val appLifecycleState: StateFlow<AppLifecycle.State>,
    private val scope: CoroutineScope,
) : ConsentRenewalProvider {
    private val _pendingRenewal = MutableStateFlow<String?>(null)
    private val signedLocally = MutableStateFlow<Set<String>>(emptySet())
    private var lastContentLocale: ContentLocale? = null

    override val pendingRenewal: StateFlow<String?> = _pendingRenewal.asStateFlow()

    override val currentPendingRenewal: String?
        get() = _pendingRenewal.value

    override fun configure() {
        scope.launch {
            combine(
                studyBundleProvider.bundle,
                account.details
                    .map { details ->
                        details?.let {
                            ConsentFields(
                                signedVersion = it.lastSignedConsentVersion,
                                isIncomplete = it.isIncomplete,
                                isAnonymousUser = it.isAnonymousUser,
                            )
                        }
                    }
                    .distinctUntilChanged(),
                onboardingCompletion.completion,
                appLifecycleState.filter { it == AppLifecycle.State.FOREGROUND },
            ) { bundle, fields, _, _ -> bundle to fields }
                .collectLatest { (bundle, fields) ->
                    evaluate(
                        bundle = bundle,
                        fields = fields,
                    )
                }
        }
    }

    override fun markSigned(version: String) {
        signedLocally.update { it + version }
        _pendingRenewal.update { pending -> pending.takeUnless { it == version } }
    }

    private suspend fun evaluate(bundle: StudyBundle?, fields: ConsentFields?) {
        clearOnContentLocaleChange()
        if (fields == null) {
            signedLocally.value = emptySet()
        } else {
            fields.signedVersion?.let { signed -> signedLocally.update { it - signed } }
        }
        when {
            fields == null || !onboardingCompletion.isComplete -> _pendingRenewal.value = null
            bundle != null -> updatePendingRenewal()
        }
    }

    /**
     * Clears the pending renewal when the variant or content locale changed since the last
     * evaluation.
     */
    private fun clearOnContentLocaleChange() {
        val contentLocale = ContentLocale(
            variant = variantProvider.currentVariant,
            locale = localeProvider.getCurrentLocale(),
        )
        if (contentLocale == lastContentLocale) return
        lastContentLocale = contentLocale
        _pendingRenewal.value = null
    }

    /**
     * Sets the pending renewal from the current requirement, keeping it while that cannot be
     * determined.
     */
    private suspend fun updatePendingRenewal() {
        val version = when (val requirement = signing.renewalRequirement()) {
            ConsentRenewalRequirement.Undetermined -> return
            ConsentRenewalRequirement.NotRequired -> null
            is ConsentRenewalRequirement.Required -> requirement.version.toString().takeIf {
                requirement.reason == ConsentRenewalRequirement.Reason.OutdatedVersion ||
                    featureFlags.isEnabled(flag = FeatureFlag.ConsentRenewalIfNeverSigned)
            }
        }
        _pendingRenewal.value = version?.takeUnless { it in signedLocally.value }
    }

    /**
     * The parts of the account details that decide a renewal; null details mean nobody is signed in.
     */
    private data class ConsentFields(
        val signedVersion: String?,
        val isIncomplete: Boolean,
        val isAnonymousUser: Boolean,
    )

    /**
     * The variant and locale the consent document is resolved in.
     */
    private data class ContentLocale(
        val variant: StudyVariant,
        val locale: Locale,
    )
}
