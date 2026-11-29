//
// This source file is part of the My Heart Counts Android open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package edu.stanford.myheartcounts.study

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.grovealliance.storage.local.KeyValueStorage

/**
 * The study tab the participant last chose, kept across launches until they sign out.
 */
interface StudyTabSelection {

    /**
     * The selected tab; [StudyTab.Home] until another one is chosen.
     */
    val selectedTab: StateFlow<StudyTab>

    /**
     * Selects [tab].
     */
    fun select(tab: StudyTab)

    /**
     * Forgets the selection, so the study opens on [StudyTab.Home] again.
     */
    fun reset()
}

/**
 * [StudyTabSelection] persisted in the app's [KeyValueStorage].
 */
class StudyTabSelectionImpl(
    private val storage: KeyValueStorage,
) : StudyTabSelection {

    private val current = MutableStateFlow(
        storage.getString(key = KEY_SELECTED_TAB)
            ?.let { id -> StudyTab.entries.firstOrNull { it.id == id } }
            ?: DEFAULT_TAB,
    )

    override val selectedTab: StateFlow<StudyTab> = current.asStateFlow()

    override fun select(tab: StudyTab) {
        current.value = tab
        storage.putString(key = KEY_SELECTED_TAB, value = tab.id)
    }

    override fun reset() {
        current.value = DEFAULT_TAB
        storage.delete(key = KEY_SELECTED_TAB)
    }

    private companion object {
        const val KEY_SELECTED_TAB = "study_selected_tab"
        val DEFAULT_TAB = StudyTab.Home
    }
}
