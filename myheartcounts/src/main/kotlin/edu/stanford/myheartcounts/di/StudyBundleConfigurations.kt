//
// This source file is part of the My Heart Counts Android open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package edu.stanford.myheartcounts.di

import edu.stanford.myheartcounts.study.MHCStudyBundleProvider
import edu.stanford.myheartcounts.study.MHCStudyBundleProviderImpl
import edu.stanford.myheartcounts.study.PackagedStudyBundleSource
import edu.stanford.myheartcounts.study.PackagedStudyBundleSourceImpl
import edu.stanford.myheartcounts.study.RemoteStudyBundleSource
import edu.stanford.myheartcounts.study.RemoteStudyBundleSourceImpl
import edu.stanford.myheartcounts.study.StudyBundleRefreshScheduler
import edu.stanford.myheartcounts.study.StudyBundleRefreshSchedulerImpl
import org.grovealliance.core.ConfigurationBuilder
import org.grovealliance.core.coroutines.Concurrency

/**
 * Registers the study bundle: its provider, the source of published bundles, and the scheduled
 * refresh.
 */
fun ConfigurationBuilder.studyBundleConfigurations() {
    module<MHCStudyBundleProvider> {
        MHCStudyBundleProviderImpl(
            studyManager = dependency(),
            variantProvider = dependency(),
            scope = dependency<Concurrency>().ioCoroutineScope(),
            ioDispatcher = dependency<Concurrency>().ioDispatcher(),
            remoteSource = dependency(),
            packagedSource = dependency(),
        )
    }
    factory<PackagedStudyBundleSource> { PackagedStudyBundleSourceImpl(context = appContext()) }
    singleton<RemoteStudyBundleSource> {
        RemoteStudyBundleSourceImpl(
            context = appContext(),
            firebaseAppConfiguration = dependency(),
            firestore = dependency(),
            ioDispatcher = dependency<Concurrency>().ioDispatcher(),
        )
    }
    module<StudyBundleRefreshScheduler> { StudyBundleRefreshSchedulerImpl(context = appContext()) }
}
