//
// This source file is part of the My Heart Counts Android open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package edu.stanford.myheartcounts

import android.app.Application
import android.content.Context
import android.os.Build
import edu.stanford.myheartcounts.account.account
import edu.stanford.myheartcounts.di.appConfigurations
import edu.stanford.myheartcounts.di.appViewModels
import edu.stanford.myheartcounts.firebase.mhcFirebase
import edu.stanford.myheartcounts.standard.MHCAppRevision
import edu.stanford.myheartcounts.standard.MHCStandard
import edu.stanford.myheartcounts.standard.consent.MHCConsentDocumentProvider
import edu.stanford.myheartcounts.standard.health.exchange.FhirExchangeIdentifiers
import edu.stanford.myheartcounts.standard.health.mhcHealth
import edu.stanford.myheartcounts.task.MHCQuestionnaireConfigSource
import org.grovealliance.account.Account
import org.grovealliance.account.name
import org.grovealliance.consent.ConsentDocument
import org.grovealliance.consent.SignatureMetadata
import org.grovealliance.consent.consent
import org.grovealliance.core.Configuration
import org.grovealliance.core.GroveApplication
import org.grovealliance.core.logging.GroveLogger
import org.grovealliance.questionnaire.QuestionnaireWriterContext
import org.grovealliance.questionnaire.questionnaire
import org.grovealliance.scheduler.SchedulerNotificationsConfiguration
import org.grovealliance.scheduler.scheduler
import org.grovealliance.study.StudyHealthConfiguration
import org.grovealliance.study.studyManager
import androidx.work.Configuration as WorkConfiguration

/**
 * The application entry point. Declares the app's dependency graph and consent document, and enables
 * logging in debug builds.
 *
 * It is also WorkManager's [WorkConfiguration.Provider]. Grove bootstraps from a content provider
 * with a higher `initOrder` than WorkManager's own initializer, so a module configured by Grove that
 * touches `WorkManager.getInstance` would otherwise find it uninitialized and throw. Supplying the
 * configuration here lets WorkManager initialize on demand, whenever it is first asked for.
 */
class MyHeartCountsApplication : Application(), GroveApplication, WorkConfiguration.Provider {

    override val workManagerConfiguration: WorkConfiguration = WorkConfiguration.Builder().build()

    override val configuration: Configuration =
        Configuration(standard = MHCStandard()) {
            mhcFirebase()

            account()
            appConfigurations()
            appViewModels()
            mhcHealth()

            scheduler(
                notifications = SchedulerNotificationsConfiguration.DEFAULT.copy(
                    smallIcon = MHCDrawables.ic_notification,
                    color = MHCColors.notification_accent,
                    channelName = MHCStrings.reminder_notification_channel_name,
                    channelDescription = MHCStrings.reminder_notification_channel_description,
                ),
            )
            studyManager(health = StudyHealthConfiguration.DEFAULT)

            questionnaire {
                configSource {
                    MHCQuestionnaireConfigSource(
                        requestMapper = dependency(),
                        questionnaires = dependency(),
                        scheduler = dependency(),
                        responseContexts = dependency(),
                        submitter = dependency(),
                        timeProvider = dependency(),
                    )
                }
                writerContext {
                    val revision = dependency<MHCAppRevision>()
                    QuestionnaireWriterContext(
                        applicationIdentifierSystem = FhirExchangeIdentifiers.WRITER_APPLICATION,
                        applicationIdentifier = revision.bundleIdentifier,
                        applicationName = FhirExchangeIdentifiers.APPLICATION_NAME,
                        applicationVersion = revision.version,
                        applicationBuild = revision.build.toString(),
                        hostModel = revision.deviceModel,
                        hostOperatingSystemName = FhirExchangeIdentifiers.OPERATING_SYSTEM,
                        hostOperatingSystemVersion = revision.osVersion,
                        hostOperatingSystemBuild = Build.ID,
                    )
                }
            }

            consent {
                document {
                    // The same source the signed PDF is rendered from, so the document a
                    // participant reads and the record kept of it cannot diverge.
                    val documentProvider = dependency<MHCConsentDocumentProvider>()
                    ConsentDocument.Text(text = documentProvider.text())
                }
                initialSignatureMetadata {
                    val account = dependency<Account>()
                    val name = account.details.value?.name
                    SignatureMetadata(
                        givenName = name?.givenName.orEmpty(),
                        familyName = name?.familyName.orEmpty(),
                        strokes = emptyList(),
                        canvasSize = null,
                    )
                }
            }
        }

    /**
     * Enables logging here rather than in `onCreate`, which runs after Grove has already configured
     * every module from its content provider — the start-up that most needs to be readable.
     */
    override fun attachBaseContext(base: Context) {
        super.attachBaseContext(base)

        GroveLogger.setLoggingEnabled(enabled = BuildConfig.DEBUG)
    }
}
