//
// This source file is part of the My Heart Counts Android open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package edu.stanford.myheartcounts.dashboard.ui

import androidx.compose.ui.Modifier
import org.grovealliance.testing.screenshot.ScreenshotTest
import org.grovealliance.ui.StringResource
import org.junit.Test

class DataEntryRowScreenshotTest : ScreenshotTest() {

    private val base = DataEntryRow(
        title = StringResource("Nicotine Exposure"),
        hint = StringResource("One question"),
        addDataLabel = StringResource("Add Data"),
        onClick = {},
    )

    @Test
    fun `DataEntryRow screenshot`() {
        screenshot { base.Content(modifier = Modifier) }
    }

    @Test
    fun `DataEntryRow collected automatically screenshot`() {
        screenshot {
            base.copy(
                title = StringResource("Sleep"),
                hint = StringResource("Collected automatically"),
                onClick = null,
            ).Content(modifier = Modifier)
        }
    }
}
