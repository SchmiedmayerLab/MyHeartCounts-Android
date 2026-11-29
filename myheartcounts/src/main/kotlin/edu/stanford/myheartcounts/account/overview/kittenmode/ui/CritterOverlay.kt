//
// This source file is part of the My Heart Counts Android open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package edu.stanford.myheartcounts.account.overview.kittenmode.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import org.grovealliance.ui.ComposableContent
import org.grovealliance.ui.theme.GroveTheme
import org.grovealliance.ui.theme.ThemePreviews
import java.util.UUID
import kotlin.time.Duration.Companion.nanoseconds
import kotlin.time.Duration.Companion.seconds

/**
 * The [critters] running across the screen, each from the frame it first appears in. The overlay
 * draws nothing else and takes no touches, so what lies beneath it stays usable.
 */
data class CritterOverlay(
    val critters: StateFlow<List<Critter>>,
) : ComposableContent {

    @Composable
    override fun Content(modifier: Modifier) {
        val critters by critters.collectAsStateWithLifecycle()
        val starts = remember { mutableMapOf<UUID, Long>() }
        var frameNanos by remember { mutableLongStateOf(0L) }
        if (critters.isEmpty()) {
            starts.clear()
            return
        }

        LaunchedEffect(Unit) {
            while (true) {
                withFrameNanos { frameNanos = it }
            }
        }
        Canvas(modifier = modifier.fillMaxSize()) {
            starts.keys.retainAll(critters.map { it.id }.toSet())
            for (critter in critters) {
                val start = starts.getOrPut(critter.id) { frameNanos }
                critter.draw(
                    scope = this,
                    elapsed = (frameNanos - start).nanoseconds,
                )
            }
        }
    }
}

private class CritterOverlayPreviewProvider : PreviewParameterProvider<CritterOverlay> {
    private val critter = Critter(
        id = UUID(0L, 0L),
        look = Critter.Look.Kitten(
            kitten = DrawnKitten(
                coat = DrawnKitten.Coat(
                    fur = Color(red = 0.96f, green = 0.65f, blue = 0.30f),
                    points = null,
                    stripes = Color(red = 0.84f, green = 0.45f, blue = 0.14f),
                    patches = null,
                    hasBib = false,
                    hasGloves = false,
                ),
                eyes = DrawnKitten.Eyes(
                    left = Color.Green,
                    right = Color.Green,
                ),
                isTiny = false,
            ),
        ),
        scale = 1f,
        track = 0.2f,
        runsRight = true,
        duration = 4.seconds,
        cadence = 3.5f,
    )

    private val base = CritterOverlay(
        critters = MutableStateFlow(
            listOf(
                critter,
                critter.copy(
                    id = UUID(0L, 1L),
                    look = Critter.Look.RedPanda(
                        redPanda = DrawnRedPanda(
                            fur = Color(red = 0.76f, green = 0.31f, blue = 0.13f),
                            hasBamboo = true,
                            hasCurledTail = false,
                        ),
                    ),
                    track = 0.4f,
                    runsRight = false,
                ),
                critter.copy(
                    id = UUID(0L, 2L),
                    look = Critter.Look.Penguin(penguin = DrawnPenguin(kind = DrawnPenguin.Kind.Emperor)),
                    track = 0.6f,
                ),
            ),
        ),
    )

    override val values = sequenceOf(base)
}

@ThemePreviews
@Composable
private fun Preview(@PreviewParameter(CritterOverlayPreviewProvider::class) content: CritterOverlay) {
    GroveTheme {
        content.Content()
    }
}
