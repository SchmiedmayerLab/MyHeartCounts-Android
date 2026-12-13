//
// This source file is part of the My Heart Counts Android open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package edu.stanford.myheartcounts.task

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import edu.stanford.myheartcounts.navigation.MHCRoute
import edu.stanford.myheartcounts.navigation.NavigationEvent
import edu.stanford.myheartcounts.navigation.Navigator
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.json.Json
import org.grovealliance.ui.ComposableContent
import org.grovealliance.ui.mutableScaffoldState

/**
 * Backs the electrocardiogram the request in [savedStateHandle] under [KEY_REQUEST] asks for: its
 * instructions, and once the participant marks it as complete, a confirmation that stays until the
 * participant leaves it. Marking it as complete settles the request through [completer]; closing
 * the instructions settles nothing.
 */
class ElectrocardiogramViewModel(
    savedStateHandle: SavedStateHandle,
    private val navigator: Navigator,
    private val mapper: ElectrocardiogramTaskMapper,
    private val completer: ElectrocardiogramEventCompleter,
) : ViewModel() {

    private val request = Json.decodeFromString(
        ElectrocardiogramRequest.serializer(),
        requireNotNull(savedStateHandle.get<String>(KEY_REQUEST)),
    )
    private var isCompleted = false
    private val instructions = mapper.mapInstructions(
        onClose = ::close,
        onMarkComplete = ::markComplete,
    )
    private val scaffoldState = mutableScaffoldState(appBar = instructions.appBar)
    private val page = MutableStateFlow<ComposableContent>(instructions.content)

    /**
     * The screen's content.
     */
    val screen = ElectrocardiogramTaskContent(
        scaffoldState = scaffoldState.asScaffoldState(),
        page = page.asStateFlow(),
    )

    private fun markComplete() {
        if (isCompleted) return
        isCompleted = true
        completer.complete(request = request)
        val completed = mapper.mapCompleted(onDone = ::close)
        scaffoldState.setAppBar(appBar = completed.appBar)
        page.value = completed.content
    }

    private fun close() {
        navigator.push(event = NavigationEvent.Close(route = MHCRoute.Electrocardiogram(request = request)))
    }

    companion object {
        /**
         * The key of the JSON-encoded [ElectrocardiogramRequest] in the view model's saved state.
         */
        const val KEY_REQUEST = "request"
    }
}
