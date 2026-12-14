//
// This source file is part of the My Heart Counts Android open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package edu.stanford.myheartcounts.onboarding

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.grovealliance.storage.local.KeyValueStorage

/**
 * Whether the participant has completed onboarding on this device.
 *
 * It decides which root the app launches into. It is set once onboarding finishes and cleared on
 * every sign-out, so a participant who signs out goes through onboarding again.
 */
interface OnboardingCompletion {

    /**
     * Whether onboarding has been completed since the last sign-out, updated whenever that changes.
     */
    val completion: StateFlow<Boolean>

    /**
     * The current value of [completion].
     */
    val isComplete: Boolean

    /**
     * Records that the participant finished onboarding.
     */
    fun markComplete()

    /**
     * Forgets a completed onboarding, so the next launch starts it again.
     */
    fun reset()
}

/**
 * [OnboardingCompletion] persisted in the app's [KeyValueStorage].
 */
class OnboardingCompletionImpl(
    private val storage: KeyValueStorage,
) : OnboardingCompletion {
    private val _completion = MutableStateFlow(storage.getBoolean(key = KEY_ONBOARDING_COMPLETE, default = false))

    override val completion: StateFlow<Boolean> = _completion.asStateFlow()

    override val isComplete: Boolean
        get() = _completion.value

    override fun markComplete() {
        storage.putBoolean(key = KEY_ONBOARDING_COMPLETE, value = true)
        _completion.value = true
    }

    override fun reset() {
        storage.delete(key = KEY_ONBOARDING_COMPLETE)
        _completion.value = false
    }

    private companion object {
        const val KEY_ONBOARDING_COMPLETE = "onboarding_flow_complete"
    }
}
