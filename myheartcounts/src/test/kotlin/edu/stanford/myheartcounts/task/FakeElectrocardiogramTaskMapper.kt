//
// This source file is part of the My Heart Counts Android open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package edu.stanford.myheartcounts.task

import org.grovealliance.ui.AsyncTextButton
import org.grovealliance.ui.GroveAppBar
import org.grovealliance.ui.GroveErrorLayout
import org.grovealliance.ui.StringResource
import org.grovealliance.ui.groveAppBar

/**
 * An [ElectrocardiogramTaskMapper] that keeps the callbacks of the pages it built, so that a test
 * can act as the participant would.
 */
class FakeElectrocardiogramTaskMapper : ElectrocardiogramTaskMapper {
    private var onClose: (() -> Unit)? = null
    private var onMarkComplete: (() -> Unit)? = null
    private var onDone: (() -> Unit)? = null

    /**
     * The instructions page every call of [mapInstructions] returns.
     */
    val instructions = ElectrocardiogramTaskPage(appBar = appBar(), content = layout(title = "Instructions"))

    /**
     * The confirmation page every call of [mapCompleted] returns.
     */
    val completed = ElectrocardiogramTaskPage(appBar = appBar(), content = layout(title = "Completed"))

    override fun mapInstructions(
        onClose: () -> Unit,
        onMarkComplete: () -> Unit,
    ): ElectrocardiogramTaskPage {
        this.onClose = onClose
        this.onMarkComplete = onMarkComplete
        return instructions
    }

    override fun mapCompleted(onDone: () -> Unit): ElectrocardiogramTaskPage {
        this.onDone = onDone
        return completed
    }

    /**
     * Closes the instructions.
     */
    fun close() {
        checkNotNull(onClose).invoke()
    }

    /**
     * Marks the electrocardiogram as complete from the instructions.
     */
    fun markComplete() {
        checkNotNull(onMarkComplete).invoke()
    }

    /**
     * Leaves the confirmation.
     */
    fun done() {
        checkNotNull(onDone).invoke()
    }

    private fun appBar(): GroveAppBar = groveAppBar {}

    private fun layout(title: String) = GroveErrorLayout(
        image = null,
        title = StringResource(text = title),
        message = StringResource(text = ""),
        primaryButton = AsyncTextButton(
            title = StringResource(text = ""),
            action = {},
        ),
    )
}
