//
// This source file is part of the My Heart Counts Android open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package edu.stanford.myheartcounts.consentrenewal

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * A [ConsentRenewalProvider] whose pending renewal is set through [setPendingRenewal], none until
 * then, and which records the versions marked as signed.
 */
class FakeConsentRenewalProvider : ConsentRenewalProvider {
    private val _pendingRenewal = MutableStateFlow<String?>(null)
    private val _signedVersions = mutableListOf<String>()

    override val pendingRenewal: StateFlow<String?> = _pendingRenewal.asStateFlow()

    override val currentPendingRenewal: String?
        get() = _pendingRenewal.value

    /**
     * Every version passed to [markSigned], in call order.
     */
    val signedVersions: List<String> get() = _signedVersions

    /**
     * Sets the pending renewal to [version].
     */
    fun setPendingRenewal(version: String?) {
        _pendingRenewal.value = version
    }

    override fun markSigned(version: String) {
        _signedVersions.add(version)
    }
}
