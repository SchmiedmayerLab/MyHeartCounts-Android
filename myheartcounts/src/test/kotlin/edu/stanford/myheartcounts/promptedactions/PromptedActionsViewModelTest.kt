//
// This source file is part of the My Heart Counts Android open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package edu.stanford.myheartcounts.promptedactions

import androidx.lifecycle.SavedStateHandle
import com.google.common.truth.Truth.assertThat
import edu.stanford.myheartcounts.navigation.FakeNavigator
import edu.stanford.myheartcounts.navigation.MHCRoute
import edu.stanford.myheartcounts.navigation.NavigationEvent
import edu.stanford.myheartcounts.overrides.AppOverrides
import edu.stanford.myheartcounts.overrides.FakeAppOverridesProvider
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.grovealliance.testing.concurrency.MainDispatcherRule
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import kotlin.time.Duration.Companion.milliseconds

@OptIn(ExperimentalCoroutinesApi::class)
class PromptedActionsViewModelTest {

    private val dispatcher = StandardTestDispatcher()

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule(testDispatcher = dispatcher)
    private val source = FakePromptedActionsSource()
    private val rejections = FakePromptedActionRejections()
    private val navigator = FakeNavigator()
    private val mapper = FakePromptedActionsMapper()
    private val overridesProvider = FakeAppOverridesProvider()
    private val demographics = PromptedActionFixtures.create(type = PromptedActionType.CompleteDemographics)
    private val verifyEmail = PromptedActionFixtures.create(type = PromptedActionType.VerifyAccountEmail)

    @Before
    fun setup() {
        source.setActions(actions = listOf(demographics, verifyEmail))
    }

    @Test
    fun `opens the demographics to complete them`() = runTest(dispatcher) {
        // given
        val viewModel = viewModel()
        runCurrent()

        // when
        requireNotNull(viewModel.rows().first().action).action()

        // then
        assertThat(navigator.pushedEvents).containsExactly(NavigationEvent.NavigateTo(route = MHCRoute.Demographics))
    }

    @Test
    fun `opens the email verification to verify the email`() = runTest(dispatcher) {
        // given
        val viewModel = viewModel()
        runCurrent()

        // when
        requireNotNull(viewModel.rows().last().action).action()

        // then
        assertThat(navigator.pushedEvents).containsExactly(NavigationEvent.NavigateTo(route = MHCRoute.VerifyEmail))
    }

    @Test
    fun `asks to confirm before it stops suggesting an action`() = runTest(dispatcher) {
        // given
        val viewModel = viewModel()
        runCurrent()

        // when
        requireNotNull(viewModel.rows().first().onStopSuggesting).invoke()
        runCurrent()

        // then
        assertThat(viewModel.dialog()).isNotNull()
        assertThat(rejections.rejected.value).isEmpty()
    }

    @Test
    fun `stops suggesting an action once confirmed`() = runTest(dispatcher) {
        // given
        val viewModel = viewModel()
        runCurrent()
        requireNotNull(viewModel.rows().first().onStopSuggesting).invoke()
        runCurrent()

        // when
        mapper.stopSuggestingDialogs.single().confirmButton.action()
        runCurrent()

        // then
        assertThat(rejections.rejected.value).containsExactly(PromptedActionType.CompleteDemographics)
    }

    @Test
    fun `keeps suggesting an action when the confirmation is dismissed`() = runTest(dispatcher) {
        // given
        val viewModel = viewModel()
        runCurrent()
        requireNotNull(viewModel.rows().first().onStopSuggesting).invoke()
        runCurrent()

        // when
        requireNotNull(viewModel.dialog()).onDismiss()
        runCurrent()

        // then
        assertThat(rejections.rejected.value).isEmpty()
        assertThat(viewModel.dialog()).isNull()
    }

    @Test
    fun `closes itself shortly after the last pending action is gone`() = runTest(dispatcher) {
        // given
        viewModel()
        runCurrent()

        // when
        source.setActions(actions = listOf(demographics.copy(isRejected = true), verifyEmail.copy(state = PromptedActionState.Completed)))
        runCurrent()
        advanceTimeBy(delayTime = 500.milliseconds)
        runCurrent()

        // then
        assertThat(navigator.pushedEvents).containsExactly(
            NavigationEvent.Close(route = MHCRoute.PromptedActions(mode = PromptedActionsMode.Pending)),
        )
    }

    @Test
    fun `stays open when opened without pending actions`() = runTest(dispatcher) {
        // given
        source.setActions(actions = listOf(demographics.copy(state = PromptedActionState.Completed)))

        // when
        viewModel(mode = PromptedActionsMode.All)
        runCurrent()
        advanceTimeBy(delayTime = 500.milliseconds)
        runCurrent()

        // then
        assertThat(navigator.pushedEvents).isEmpty()
    }

    @Test
    fun `lists only the pending actions the overrides let through`() = runTest(dispatcher) {
        // given
        overridesProvider.setOverrides(
            overrides = AppOverrides.NONE.copy(
                promptedActionsFilter = PromptedActionsFilter.Except(ids = setOf(PromptedActionType.CompleteDemographics.id)),
            ),
        )

        // when
        val viewModel = viewModel()
        runCurrent()

        // then
        assertThat(viewModel.rows()).hasSize(1)
    }

    @Test
    fun `lists every action regardless of the overrides when listing all`() = runTest(dispatcher) {
        // given
        overridesProvider.setOverrides(
            overrides = AppOverrides.NONE.copy(promptedActionsFilter = PromptedActionsFilter.Only(ids = emptySet())),
        )

        // when
        val viewModel = viewModel(mode = PromptedActionsMode.All)
        runCurrent()

        // then
        assertThat(viewModel.rows()).hasSize(2)
    }

    private fun viewModel(mode: PromptedActionsMode = PromptedActionsMode.Pending) = PromptedActionsViewModel(
        savedStateHandle = SavedStateHandle(mapOf(PromptedActionsViewModel.KEY_MODE to mode.name)),
        source = source,
        rejections = rejections,
        navigator = navigator,
        mapper = mapper,
        overridesProvider = overridesProvider,
    )

    private fun PromptedActionsViewModel.rows() = screen.sections.value.sections.first().actionRows()

    private fun PromptedActionsViewModel.dialog() = screen.scaffoldState.widgets.value.dialog
}
