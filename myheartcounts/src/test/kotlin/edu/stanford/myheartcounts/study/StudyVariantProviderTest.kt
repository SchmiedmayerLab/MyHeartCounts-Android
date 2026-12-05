//
// This source file is part of the My Heart Counts Android open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package edu.stanford.myheartcounts.study

import com.google.common.truth.Truth.assertThat
import edu.stanford.myheartcounts.model.StudyVariant
import org.grovealliance.storage.local.InMemoryKeyValueStorage
import org.grovealliance.storage.local.KeyValueStorage
import org.grovealliance.storage.local.KeyValueStorageFactory
import org.grovealliance.storage.local.KeyValueStorageType
import org.junit.Test

class StudyVariantProviderTest {

    private val storage = InMemoryKeyValueStorage()
    private val storageFactory = object : KeyValueStorageFactory {
        override fun create(
            fileName: String,
            type: KeyValueStorageType,
        ): KeyValueStorage = storage
    }

    @Test
    fun `applies the Stanford variant until one is selected`() {
        // when
        val variant = provider().currentVariant

        // then
        assertThat(variant).isEqualTo(StudyVariant.Stanford)
    }

    @Test
    fun `remembers the selected variant across instances`() {
        // given
        provider().select(variant = StudyVariant.Imperial)

        // when
        val variant = provider().currentVariant

        // then
        assertThat(variant).isEqualTo(StudyVariant.Imperial)
    }

    @Test
    fun `falls back to the Stanford variant once cleared`() {
        // given
        val provider = provider()
        provider.select(variant = StudyVariant.Imperial)

        // when
        provider.clear()

        // then
        assertThat(provider.currentVariant).isEqualTo(StudyVariant.Stanford)
        assertThat(provider().currentVariant).isEqualTo(StudyVariant.Stanford)
    }

    private fun provider() = StudyVariantProviderImpl(storageFactory = storageFactory)
}
