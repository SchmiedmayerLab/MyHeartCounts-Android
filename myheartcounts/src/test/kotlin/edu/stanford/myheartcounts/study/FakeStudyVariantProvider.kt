//
// This source file is part of the My Heart Counts Android open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package edu.stanford.myheartcounts.study

import edu.stanford.myheartcounts.model.StudyVariant
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * [StudyVariantProvider] holding the variant in memory.
 */
class FakeStudyVariantProvider : StudyVariantProvider {
    private val current = MutableStateFlow(StudyVariant.Stanford)

    override val variant: StateFlow<StudyVariant> = current.asStateFlow()

    override val currentVariant: StudyVariant get() = current.value

    override fun select(variant: StudyVariant) {
        current.value = variant
    }

    override fun clear() {
        current.value = StudyVariant.Stanford
    }
}
