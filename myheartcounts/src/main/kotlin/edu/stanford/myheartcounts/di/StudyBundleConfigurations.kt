//
// This source file is part of the My Heart Counts Android open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package edu.stanford.myheartcounts.di

import edu.stanford.myheartcounts.study.MHCStudyBundleProvider
import edu.stanford.myheartcounts.study.MHCStudyBundleProviderImpl
import edu.stanford.myheartcounts.study.NetworkConnectivityProvider
import edu.stanford.myheartcounts.study.NetworkConnectivityProviderImpl
import edu.stanford.myheartcounts.study.OverridableStudyBundleArchiveSource
import edu.stanford.myheartcounts.study.PackagedStudyBundleSource
import edu.stanford.myheartcounts.study.PackagedStudyBundleSourceImpl
import edu.stanford.myheartcounts.study.RemoteStudyBundleSource
import edu.stanford.myheartcounts.study.RemoteStudyBundleSourceImpl
import edu.stanford.myheartcounts.study.StudyBundleArchiveSource
import edu.stanford.myheartcounts.study.StudyBundleArchiveSourceImpl
import edu.stanford.myheartcounts.study.StudyBundleRefreshScheduler
import edu.stanford.myheartcounts.study.StudyBundleRefreshSchedulerImpl
import org.grovealliance.core.ConfigurationBuilder
import org.grovealliance.core.coroutines.Concurrency

/**
 * Registers the study bundle: its provider, the source of published bundles with the archive
 * download and network connectivity it uses, and the scheduled refresh.
 */
fun ConfigurationBuilder.studyBundleConfigurations() {
    module<MHCStudyBundleProvider> {
        MHCStudyBundleProviderImpl(
            studyManager = dependency(),
            variantProvider = dependency(),
            localeProvider = dependency(),
            scope = dependency<Concurrency>().ioCoroutineScope(),
            ioDispatcher = dependency<Concurrency>().ioDispatcher(),
            remoteSource = dependency(),
            packagedSource = dependency(),
            overridesProvider = dependency(),
        )
    }
    factory<PackagedStudyBundleSource> { PackagedStudyBundleSourceImpl(context = appContext()) }
    singleton<RemoteStudyBundleSource> {
        RemoteStudyBundleSourceImpl(
            cacheDirectory = appContext().cacheDir,
            archiveSource = dependency(),
            connectivityProvider = dependency(),
            ioDispatcher = dependency<Concurrency>().ioDispatcher(),
        )
    }
    singleton<StudyBundleArchiveSource> {
        OverridableStudyBundleArchiveSource(
            publishedSource = dependency(identifier = PUBLISHED_ARCHIVE_SOURCE),
            overridesProvider = dependency(),
            ioDispatcher = dependency<Concurrency>().ioDispatcher(),
        )
    }
    singleton<StudyBundleArchiveSource>(identifier = PUBLISHED_ARCHIVE_SOURCE) {
        StudyBundleArchiveSourceImpl(
            firebaseAppConfiguration = dependency(),
            firestore = dependency(),
        )
    }
    singleton<NetworkConnectivityProvider> { NetworkConnectivityProviderImpl(context = appContext()) }
    module<StudyBundleRefreshScheduler> { StudyBundleRefreshSchedulerImpl(context = appContext()) }
}

/**
 * Identifies the archive source that downloads the bundles published on the study's backend.
 */
private const val PUBLISHED_ARCHIVE_SOURCE = "published"
