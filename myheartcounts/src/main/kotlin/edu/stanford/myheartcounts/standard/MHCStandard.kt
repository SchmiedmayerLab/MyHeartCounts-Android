//
// This source file is part of the My Heart Counts Android open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package edu.stanford.myheartcounts.standard

import androidx.health.connect.client.records.Record
import edu.stanford.myheartcounts.firebase.mhcFirebaseLogger
import edu.stanford.myheartcounts.healthstats.HealthStatsSync
import edu.stanford.myheartcounts.notification.MHCPushTokenSynchronizer
import edu.stanford.myheartcounts.standard.health.HealthUploadWorker
import edu.stanford.myheartcounts.standard.health.MHCHealthDataHandler
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import org.grovealliance.account.Account
import org.grovealliance.account.observeIsSignedIn
import org.grovealliance.core.ApplicationModule
import org.grovealliance.core.Standard
import org.grovealliance.core.coroutines.Concurrency
import org.grovealliance.core.coroutines.runCatchingAsync
import org.grovealliance.core.dependency
import org.grovealliance.firebase.FirebaseAppConfiguration
import org.grovealliance.health.HealthConstraint
import org.grovealliance.health.RecordType
import org.grovealliance.study.StudyManager

/**
 * The single place the app's participant data flows through on its way to the backend.
 *
 * Grove modules that produce data — Health Connect records, questionnaire responses, consent — hand
 * it to the [Standard], which decides where it is stored: the Firestore and Cloud Storage layout
 * of the shared study dataset.
 *
 * It is also the app's [HealthConstraint]: Grove's health module reaches its constraint by casting
 * the configured standard, so health collection only works because this type implements it.
 *
 * Every backend operation is deferred until Firebase has been initialized, because the app talks to
 * a different Firebase project per region and which one is only known once the participant has
 * selected their country during onboarding.
 */
class MHCStandard : Standard, HealthConstraint {

    private val firebaseAppConfiguration by dependency<FirebaseAppConfiguration>()
    private val applicationModule by dependency<ApplicationModule>()
    private val account by dependency<Account>()
    private val concurrency by dependency<Concurrency>()
    private val pushTokens by dependency<MHCPushTokenSynchronizer>()
    private val environmentTracker by dependency<MHCEnvironmentTracker>()
    private val healthData by dependency<MHCHealthDataHandler>()
    private val healthStats by dependency<HealthStatsSync>()
    private val studyManager by dependency<StudyManager>()
    private val signOutCleanup by dependency<SignOutCleanup>()

    private val ioScope by lazy { concurrency.ioCoroutineScope() }
    private val logger by mhcFirebaseLogger()
    private val handledSignInStateFlow = MutableStateFlow<Boolean?>(null)

    /**
     * Whether a participant was signed in as of the last sign-in state change whose handling has
     * finished, including the cleanup after a sign-out; `null` until the first state is handled,
     * which is only once Firebase is configured.
     *
     * While it differs from the account's current state, a change is still being handled.
     */
    val handledSignInState: StateFlow<Boolean?> = handledSignInStateFlow.asStateFlow()

    override fun configure() {
        ioScope.launch {
            firebaseAppConfiguration.awaitConfigured()
            logger.i { "Firebase is available; the standard is ready to deliver data." }

            environmentTracker.start(scope = ioScope)

            var wasSignedIn = false
            account.observeIsSignedIn().collect { isSignedIn ->
                runCatchingAsync {
                    when {
                        isSignedIn -> onSignedIn()
                        // Only a real sign-out is worth tearing anything down for. The first emission
                        // is the state at launch, and for a launch with nobody signed in there is
                        // nothing running yet to stop.
                        wasSignedIn -> onSignedOut()
                        else -> Unit
                    }
                }.onFailure { throwable ->
                    // Letting a failure escape would end this collection, and with it the handling of
                    // every later sign-in and sign-out.

                    logger.e(throwable) { "Handling a sign-in state change failed; waiting for the next one." }
                }
                wasSignedIn = isSignedIn
                handledSignInStateFlow.value = isSignedIn
            }
        }
    }

    /**
     * Tears down the session while the participant is still authenticated.
     *
     * Called by [MHCAccountService][edu.stanford.myheartcounts.account.MHCAccountService] rather
     * than by a Grove event, because everything here needs credentials that a sign-out has already
     * taken away by the time Grove reports it.
     */
    suspend fun willSignOut() {
        healthStats.stop()
        pushTokens.clear()
        signOutCleanup.beforeSignOut()
    }

    override suspend fun <T : Record> handleNewRecords(addedRecords: Set<T>, type: RecordType<out T>) {
        requireSignedIn()
        if (!isCollecting()) return
        healthStats.requestRefresh()
        healthData.handleNewRecords(records = addedRecords, type = type)
    }

    override suspend fun <T : Record> handleDeletedRecords(deletedRecordIds: Set<String>, type: RecordType<out T>) {
        requireSignedIn()
        if (!isCollecting()) return
        healthStats.requestRefresh()
        healthData.handleDeletedRecords(recordIds = deletedRecordIds, type = type)
    }

    override suspend fun <T : Record> onFullyResyncRequired(type: RecordType<out T>) {
        healthData.onFullyResyncRequired(type = type)
    }

    private suspend fun onSignedIn() {
        healthStats.start()
        pushTokens.synchronize()
        // The tracker's own triggers only fire on a change, and the push it makes at start-up is
        // dropped when nobody is signed in yet — which is every first run.
        environmentTracker.pushAll()
        // An archive an earlier session was interrupted uploading belongs to whoever was signed in
        // then, so retrying it has to wait until somebody is signed in again.
        healthData.recoverInterruptedUploads()
        HealthUploadWorker.schedule(context = applicationModule.requireContext())
    }

    private suspend fun onSignedOut() {
        logger.i { "The participant signed out." }
        healthStats.stop()
        // Sign-outs the app did not initiate, such as a revoked session, never pass through
        // willSignOut.
        signOutCleanup.afterSignOut()
        HealthUploadWorker.cancel(context = applicationModule.requireContext())
    }

    /**
     * Fails while nobody is signed in, which includes the moments after launch before the account has
     * restored, so the health module keeps the changes and delivers them again on a later poll.
     */
    private fun requireSignedIn() = check(account.isSignedIn) { "No participant is signed in to take health data yet." }

    /**
     * Whether health data should be collected at all.
     *
     * Only for a signed-in participant who is enrolled in the study. Collection can keep delivering
     * for a while after an unenrollment, and those samples have neither a place to go nor consent
     * behind them.
     */
    private suspend fun isCollecting(): Boolean =
        account.isSignedIn && studyManager.studyEnrollments().isNotEmpty()
}
