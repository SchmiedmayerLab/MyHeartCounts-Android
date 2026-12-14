//
// This source file is part of the My Heart Counts Android open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package edu.stanford.myheartcounts.healthproviders

import edu.stanford.myheartcounts.healthproviders.ui.HealthProviderActionRow
import edu.stanford.myheartcounts.healthproviders.ui.HealthProviderStatusRow
import org.grovealliance.ui.GroveSection
import org.grovealliance.ui.GroveSectionList

internal fun GroveSectionList.provider(provider: HealthProvider): GroveSection = sections.single { it.key == provider.id }

internal fun GroveSection.statusRow(): HealthProviderStatusRow = rows().first() as HealthProviderStatusRow

internal fun GroveSection.actionRows(): List<HealthProviderActionRow> = rows().drop(1).map { it as HealthProviderActionRow }

private fun GroveSection.rows() = elements
    .filterIsInstance<GroveSection.Element.Card>()
    .flatMap { it.rows }
    .map { it.content }
