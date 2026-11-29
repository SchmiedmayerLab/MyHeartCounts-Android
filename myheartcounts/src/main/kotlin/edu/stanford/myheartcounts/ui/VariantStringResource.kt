//
// This source file is part of the My Heart Counts Android open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package edu.stanford.myheartcounts.ui

import android.content.Context
import androidx.annotation.StringRes
import androidx.compose.runtime.Immutable
import edu.stanford.myheartcounts.model.StudyVariant
import edu.stanford.myheartcounts.study.StudyVariantProvider
import org.grovealliance.core.requireDependency
import org.grovealliance.ui.StringResource

/**
 * Text that differs between the study variants whatever the app's language: [stanford] or
 * [imperial], whichever belongs to the participant's variant at the time the text is shown.
 *
 * Outside a configured app, such as in previews and screenshot tests, the [stanford] text is shown.
 */
@Immutable
data class VariantStringResource(
    val stanford: StringResource,
    val imperial: StringResource,
) : StringResource {

    constructor(@StringRes stanford: Int, @StringRes imperial: Int) : this(
        stanford = StringResource(stanford),
        imperial = StringResource(imperial),
    )

    override fun get(context: Context): String = when (currentVariant()) {
        StudyVariant.Stanford -> stanford
        StudyVariant.Imperial -> imperial
    }.get(context)

    private fun currentVariant(): StudyVariant =
        runCatching { requireDependency<StudyVariantProvider>().currentVariant }
            .getOrDefault(StudyVariant.Stanford)
}
