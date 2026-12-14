//
// This source file is part of the My Heart Counts Android open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package edu.stanford.myheartcounts.promptedactions

/**
 * Narrows down which prompted actions are suggested to the participant.
 */
sealed interface PromptedActionsFilter {

    /**
     * Keeps the [actions] this filter lets through, in their order.
     */
    fun apply(actions: List<PromptedAction>): List<PromptedAction>

    /**
     * Lets every action through.
     */
    data object None : PromptedActionsFilter {
        override fun apply(actions: List<PromptedAction>): List<PromptedAction> = actions
    }

    /**
     * Lets through only the actions whose id is among [ids].
     */
    data class Only(val ids: Set<String>) : PromptedActionsFilter {
        override fun apply(actions: List<PromptedAction>): List<PromptedAction> = actions.filter { it.type.id in ids }
    }

    /**
     * Lets through every action except those whose id is among [ids].
     */
    data class Except(val ids: Set<String>) : PromptedActionsFilter {
        override fun apply(
            actions: List<PromptedAction>,
        ): List<PromptedAction> = actions.filterNot { it.type.id in ids }
    }
}
