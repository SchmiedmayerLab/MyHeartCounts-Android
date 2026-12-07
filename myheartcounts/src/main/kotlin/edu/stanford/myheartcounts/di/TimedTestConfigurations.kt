//
// This source file is part of the My Heart Counts Android open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package edu.stanford.myheartcounts.di

import edu.stanford.myheartcounts.dashboard.pastdata.PastTimedWalkTestResultsMapper
import edu.stanford.myheartcounts.dashboard.pastdata.PastTimedWalkTestResultsMapperImpl
import edu.stanford.myheartcounts.timedtest.GpsDistanceStrategy
import edu.stanford.myheartcounts.timedtest.LocationTracker
import edu.stanford.myheartcounts.timedtest.LocationTrackerImpl
import edu.stanford.myheartcounts.timedtest.StepCounter
import edu.stanford.myheartcounts.timedtest.StepCounterImpl
import edu.stanford.myheartcounts.timedtest.StepsDistanceStrategy
import edu.stanford.myheartcounts.timedtest.TimedTestAlert
import edu.stanford.myheartcounts.timedtest.TimedTestAlertImpl
import edu.stanford.myheartcounts.timedtest.TimedTestController
import edu.stanford.myheartcounts.timedtest.TimedTestControllerImpl
import edu.stanford.myheartcounts.timedtest.TimedTestForeground
import edu.stanford.myheartcounts.timedtest.TimedTestForegroundImpl
import edu.stanford.myheartcounts.timedtest.TimedTestLauncher
import edu.stanford.myheartcounts.timedtest.TimedTestLauncherImpl
import edu.stanford.myheartcounts.timedtest.TimedTestMapper
import edu.stanford.myheartcounts.timedtest.TimedTestMapperImpl
import edu.stanford.myheartcounts.timedtest.TimedTestObservationMapper
import edu.stanford.myheartcounts.timedtest.TimedTestObservationMapperImpl
import edu.stanford.myheartcounts.timedtest.TimedTestResultDecoder
import edu.stanford.myheartcounts.timedtest.TimedTestResultDecoderImpl
import edu.stanford.myheartcounts.timedtest.TimedTestResultRowMapper
import edu.stanford.myheartcounts.timedtest.TimedTestResultRowMapperImpl
import edu.stanford.myheartcounts.timedtest.TimedTestResultSource
import edu.stanford.myheartcounts.timedtest.TimedTestResultSourceImpl
import edu.stanford.myheartcounts.timedtest.TimedTestResultUploader
import edu.stanford.myheartcounts.timedtest.TimedTestResultUploaderImpl
import edu.stanford.myheartcounts.timedtest.TimedTestStorage
import edu.stanford.myheartcounts.timedtest.TimedTestStorageImpl
import edu.stanford.myheartcounts.timedtest.TimedTestTaskCompleter
import edu.stanford.myheartcounts.timedtest.TimedTestTaskCompleterImpl
import org.grovealliance.core.ConfigurationBuilder
import org.grovealliance.core.coroutines.Concurrency

/**
 * Registers the timed walking and running tests: storing and reading their results, running them,
 * and their screen.
 */
fun ConfigurationBuilder.timedTestConfigurations() {
    timedTestResultConfigurations()
    timedTestRunConfigurations()
    timedTestScreenConfigurations()
}

/**
 * Registers how timed test results are stored and read.
 */
private fun ConfigurationBuilder.timedTestResultConfigurations() {
    singleton<TimedTestObservationMapper> {
        TimedTestObservationMapperImpl(timeProvider = dependency(), fhirValueMapper = dependency())
    }
    singleton<TimedTestResultDecoder> { TimedTestResultDecoderImpl() }
    singleton<TimedTestResultUploader> {
        TimedTestResultUploaderImpl(
            firestore = dependency(),
            appRevision = dependency(),
            studyManager = dependency(),
            mapper = dependency(),
        )
    }
    singleton<TimedTestResultSource> {
        TimedTestResultSourceImpl(
            account = dependency(),
            firestore = dependency(),
            decoder = dependency(),
            processingDispatcher = dependency<Concurrency>().defaultDispatcher(),
        )
    }
}

/**
 * Registers how a timed test runs and completes its task.
 */
private fun ConfigurationBuilder.timedTestRunConfigurations() {
    singleton<StepCounter> {
        StepCounterImpl(
            context = appContext(),
            timeProvider = dependency(),
        )
    }
    singleton<LocationTracker> {
        LocationTrackerImpl(
            context = appContext(),
            timeProvider = dependency(),
        )
    }
    singleton<GpsDistanceStrategy> {
        GpsDistanceStrategy(
            tracker = dependency(),
            permissionChecker = dependency(),
            featureFlags = dependency(),
        )
    }
    singleton<StepsDistanceStrategy> { StepsDistanceStrategy() }
    singleton<TimedTestStorage> { TimedTestStorageImpl(storage = dependency()) }
    singleton<TimedTestForeground> {
        TimedTestForegroundImpl(
            context = appContext(),
            appLifecycle = dependency(),
        )
    }
    singleton<TimedTestAlert> { TimedTestAlertImpl(context = appContext()) }
    singleton<TimedTestTaskCompleter> {
        TimedTestTaskCompleterImpl(
            scheduler = dependency(),
            scheduleCalculator = dependency(),
            timeProvider = dependency(),
        )
    }
    module<TimedTestController> {
        TimedTestControllerImpl(
            account = dependency(),
            permissionChecker = dependency(),
            stepCounter = dependency(),
            // In order of preference; counting steps always gives a distance, so it comes last.
            distanceStrategies = listOf(
                dependency<GpsDistanceStrategy>(),
                dependency<StepsDistanceStrategy>(),
            ),
            storage = dependency(),
            foreground = dependency(),
            alert = dependency(),
            taskCompleter = dependency(),
            uploader = dependency(),
            timeProvider = dependency(),
            scope = dependency<Concurrency>().mainCoroutineScope(),
        )
    }
}

/**
 * Registers the mappers of the timed test screen and of the past results screen.
 */
private fun ConfigurationBuilder.timedTestScreenConfigurations() {
    singleton<PastTimedWalkTestResultsMapper> { PastTimedWalkTestResultsMapperImpl(resultMapper = dependency()) }
    singleton<TimedTestResultRowMapper> {
        TimedTestResultRowMapperImpl(
            timeProvider = dependency(),
            unitsProvider = dependency(),
        )
    }
    singleton<TimedTestMapper> {
        TimedTestMapperImpl(
            resultMapper = dependency(),
            timeProvider = dependency(),
        )
    }
    singleton<TimedTestLauncher> {
        TimedTestLauncherImpl(
            navigator = dependency(),
            featureFlags = dependency(),
        )
    }
}
