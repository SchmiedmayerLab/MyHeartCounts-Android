//
// This source file is part of the My Heart Counts Android open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package edu.stanford.myheartcounts.di

import edu.stanford.myheartcounts.task.CompletableEventSource
import edu.stanford.myheartcounts.task.CompletableEventSourceImpl
import edu.stanford.myheartcounts.task.ElectrocardiogramEventCompleter
import edu.stanford.myheartcounts.task.ElectrocardiogramEventCompleterImpl
import edu.stanford.myheartcounts.task.ElectrocardiogramTaskMapper
import edu.stanford.myheartcounts.task.ElectrocardiogramTaskMapperImpl
import org.grovealliance.core.ConfigurationBuilder
import org.grovealliance.core.coroutines.Concurrency

/**
 * Registers the electrocardiogram screen's mapper and the completion of the events it settles.
 */
fun ConfigurationBuilder.electrocardiogramConfigurations() {
    singleton<ElectrocardiogramEventCompleter> {
        ElectrocardiogramEventCompleterImpl(
            scheduler = dependency(),
            completableEventSource = dependency(),
            timeProvider = dependency(),
            scope = dependency<Concurrency>().ioCoroutineScope(),
        )
    }
    factory<CompletableEventSource> {
        CompletableEventSourceImpl(
            scheduler = dependency(),
            scheduleCalculator = dependency(),
            timeProvider = dependency(),
        )
    }
    factory<ElectrocardiogramTaskMapper> { ElectrocardiogramTaskMapperImpl() }
}
