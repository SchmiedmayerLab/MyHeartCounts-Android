//
// This source file is part of the My Heart Counts Android open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package edu.stanford.myheartcounts.task

import androidx.lifecycle.SavedStateHandle
import com.google.common.truth.Truth.assertThat
import edu.stanford.myheartcounts.navigation.FakeNavigator
import edu.stanford.myheartcounts.navigation.MHCRoute
import edu.stanford.myheartcounts.navigation.NavigationEvent
import kotlinx.serialization.json.Json
import org.junit.Test

class ElectrocardiogramViewModelTest {

    private val navigator = FakeNavigator()
    private val mapper = FakeElectrocardiogramTaskMapper()
    private val completer = FakeElectrocardiogramEventCompleter()
    private val request = ElectrocardiogramRequest.ScheduledEvent(
        taskId = "ecg",
        occurrenceStartMillis = 0L,
        completesEvent = true,
    )

    @Test
    fun `shows the instructions`() {
        // when
        val viewModel = viewModel()

        // then
        assertThat(viewModel.screen.page.value).isEqualTo(mapper.instructions.content)
        assertThat(viewModel.screen.scaffoldState.widgets.value.appBar).isEqualTo(mapper.instructions.appBar)
    }

    @Test
    fun `settles the request and shows the confirmation when it is marked as complete`() {
        // given
        val viewModel = viewModel()

        // when
        mapper.markComplete()

        // then
        assertThat(completer.completedRequests).containsExactly(request)
        assertThat(viewModel.screen.page.value).isEqualTo(mapper.completed.content)
        assertThat(viewModel.screen.scaffoldState.widgets.value.appBar).isEqualTo(mapper.completed.appBar)
        assertThat(navigator.pushedEvents).isEmpty()
    }

    @Test
    fun `settles the request only once`() {
        // given
        viewModel()

        // when
        mapper.markComplete()
        mapper.markComplete()

        // then
        assertThat(completer.completedRequests).containsExactly(request)
    }

    @Test
    fun `closes from the confirmation`() {
        // given
        viewModel()
        mapper.markComplete()

        // when
        mapper.done()

        // then
        assertThat(navigator.pushedEvents).containsExactly(
            NavigationEvent.Close(route = MHCRoute.Electrocardiogram(request = request)),
        )
    }

    @Test
    fun `closes without settling the request`() {
        // given
        viewModel()

        // when
        mapper.close()

        // then
        assertThat(completer.completedRequests).isEmpty()
        assertThat(navigator.pushedEvents).containsExactly(
            NavigationEvent.Close(route = MHCRoute.Electrocardiogram(request = request)),
        )
    }

    private fun viewModel() = ElectrocardiogramViewModel(
        savedStateHandle = SavedStateHandle(
            mapOf(ElectrocardiogramViewModel.KEY_REQUEST to Json.encodeToString(ElectrocardiogramRequest.serializer(), request)),
        ),
        navigator = navigator,
        mapper = mapper,
        completer = completer,
    )
}
