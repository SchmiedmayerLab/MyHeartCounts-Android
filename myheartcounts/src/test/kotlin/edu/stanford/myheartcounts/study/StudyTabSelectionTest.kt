//
// This source file is part of the My Heart Counts Android open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package edu.stanford.myheartcounts.study

import com.google.common.truth.Truth.assertThat
import org.grovealliance.storage.local.InMemoryKeyValueStorage
import org.junit.Test

class StudyTabSelectionTest {

    private val storage = InMemoryKeyValueStorage()

    @Test
    fun `starts on the home tab when no tab was chosen`() {
        // when
        val selectedTab = selection().selectedTab.value

        // then
        assertThat(selectedTab).isEqualTo(StudyTab.Home)
    }

    @Test
    fun `restores the tab chosen before`() {
        // given
        selection().select(tab = StudyTab.HeartHealth)

        // when
        val selectedTab = selection().selectedTab.value

        // then
        assertThat(selectedTab).isEqualTo(StudyTab.HeartHealth)
    }

    @Test
    fun `returns to the home tab once reset`() {
        // given
        val selection = selection()
        selection.select(tab = StudyTab.Upcoming)

        // when
        selection.reset()

        // then
        assertThat(selection.selectedTab.value).isEqualTo(StudyTab.Home)
        assertThat(selection().selectedTab.value).isEqualTo(StudyTab.Home)
    }

    @Test
    fun `stores the tab by its id`() {
        // when
        selection().select(tab = StudyTab.HeartHealth)

        // then
        assertThat(storage.getString(key = "study_selected_tab")).isEqualTo("heartHealth")
    }

    private fun selection() = StudyTabSelectionImpl(storage = storage)
}
