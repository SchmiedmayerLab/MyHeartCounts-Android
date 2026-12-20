//
// This source file is part of the My Heart Counts Android open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package edu.stanford.myheartcounts.study

import com.google.common.truth.Truth.assertThat
import org.grovealliance.storage.local.InMemoryKeyValueStorage
import org.grovealliance.testing.concurrency.MainDispatcherRule
import org.grovealliance.ui.GroveFloatingNavBar
import org.junit.Rule
import org.junit.Test

class StudyViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val tabSelection = StudyTabSelectionImpl(storage = InMemoryKeyValueStorage())
    private val viewModel by lazy { StudyViewModel(tabSelection = tabSelection) }
    private val navBar by lazy { viewModel.screen.scaffoldState.widgets.value.navBar as GroveFloatingNavBar }

    @Test
    fun `selects the clicked tab`() {
        // when
        navBar.items[StudyTab.Upcoming.ordinal].onClick()

        // then
        assertThat(viewModel.screen.selectedTab.value).isEqualTo(StudyTab.Upcoming)
        assertThat(tabSelection.selectedTab.value).isEqualTo(StudyTab.Upcoming)
        assertThat(navBar.selectedIndex.value).isEqualTo(StudyTab.Upcoming.ordinal)
    }

    @Test
    fun `highlights the tab chosen before`() {
        // given
        tabSelection.select(tab = StudyTab.HeartHealth)

        // when
        val selectedIndex = navBar.selectedIndex.value

        // then
        assertThat(selectedIndex).isEqualTo(StudyTab.HeartHealth.ordinal)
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
