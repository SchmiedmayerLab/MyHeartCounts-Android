//
// This source file is part of the My Heart Counts Android open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package edu.stanford.myheartcounts.di

import edu.stanford.myheartcounts.timedtest.TimedTestObservationMapper
import edu.stanford.myheartcounts.timedtest.TimedTestObservationMapperImpl
import edu.stanford.myheartcounts.timedtest.TimedTestResultDecoder
import edu.stanford.myheartcounts.timedtest.TimedTestResultDecoderImpl
import edu.stanford.myheartcounts.timedtest.TimedTestResultUploader
import edu.stanford.myheartcounts.timedtest.TimedTestResultUploaderImpl
import org.grovealliance.core.ConfigurationBuilder

/**
 * Registers the timed walking and running tests: storing and reading their results.
 */
fun ConfigurationBuilder.timedTestConfigurations() {
    timedTestResultConfigurations()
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
}
