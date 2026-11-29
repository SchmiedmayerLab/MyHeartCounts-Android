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

class StudyViewModelTest {

    private val tabSelection = StudyTabSelectionImpl(storage = InMemoryKeyValueStorage())
    private val viewModel = StudyViewModel(tabSelection = tabSelection)

    @Test
    fun `selects the clicked tab`() {
        // when
        viewModel.screen.actionSink.push(StudyAction.TabClicked(tab = StudyTab.Upcoming))

        // then
        assertThat(viewModel.screen.selectedTab.value).isEqualTo(StudyTab.Upcoming)
        assertThat(tabSelection.selectedTab.value).isEqualTo(StudyTab.Upcoming)
    }

    @Test
    fun `returns to the home tab on back`() {
        // given
        viewModel.screen.actionSink.push(StudyAction.TabClicked(tab = StudyTab.HeartHealth))

        // when
        viewModel.screen.actionSink.push(StudyAction.BackPressed)

        // then
        assertThat(tabSelection.selectedTab.value).isEqualTo(StudyTab.Home)
    }
}
