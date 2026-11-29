//
// This source file is part of the My Heart Counts Android open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package edu.stanford.myheartcounts.privacy

import com.google.common.truth.Truth.assertThat
import edu.stanford.myheartcounts.MHCStrings
import edu.stanford.myheartcounts.navigation.FakeNavigator
import edu.stanford.myheartcounts.ui.MarkdownDocumentLayout
import edu.stanford.myheartcounts.ui.WebPageLayout
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.runTest
import org.grovealliance.markdown.MarkdownDocument
import org.grovealliance.testing.concurrency.MainDispatcherRule
import org.grovealliance.ui.StringResource
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class PrivacyPolicyViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()
    private val source = FakePrivacyPolicySource()
    private val navigator = FakeNavigator()
    private val notice = MarkdownDocument.process(text = "## Privacy Notice")

    @Test
    fun `shows the privacy notice`() {
        // given
        source.setPrivacyPolicy(privacyPolicy = Result.success(PrivacyPolicy.Notice(document = notice)))

        // when
        val viewModel = viewModel()

        // then
        val layout = viewModel.content().layout as MarkdownDocumentLayout
        assertThat(layout.document).isEqualTo(notice)
        assertThat(layout.header).isNull()
    }

    @Test
    fun `shows the privacy policy website`() {
        // given
        source.setPrivacyPolicy(privacyPolicy = Result.success(PrivacyPolicy.Website(url = WEBSITE)))

        // when
        val viewModel = viewModel()

        // then
        val layout = viewModel.content().layout as WebPageLayout
        assertThat(layout.url).isEqualTo(WEBSITE)
    }

    @Test
    fun `offers to try again when there is no privacy policy`() {
        // when
        val viewModel = viewModel()

        // then
        val error = viewModel.screen.state.value as PrivacyPolicyScreenState.Error
        assertThat(error.layout.message).isEqualTo(StringResource(MHCStrings.privacy_policy_error_message))
    }

    @Test
    fun `offers to try again when the privacy policy cannot be loaded`() {
        // given
        source.setPrivacyPolicy(privacyPolicy = Result.failure(IllegalStateException("unavailable")))

        // when
        val viewModel = viewModel()

        // then
        val error = viewModel.screen.state.value as PrivacyPolicyScreenState.Error
        assertThat(error.layout.message).isEqualTo(StringResource(MHCStrings.privacy_policy_error_message))
    }

    @Test
    fun `loads the privacy policy again when retried`() = runTest {
        // given
        source.setPrivacyPolicy(privacyPolicy = Result.failure(IllegalStateException("unavailable")))
        val viewModel = viewModel()
        val error = viewModel.screen.state.value as PrivacyPolicyScreenState.Error
        source.setPrivacyPolicy(privacyPolicy = Result.success(PrivacyPolicy.Notice(document = notice)))

        // when
        error.layout.primaryButton.action()

        // then
        assertThat(source.reads).isEqualTo(2)
        assertThat(viewModel.content().layout).isInstanceOf(MarkdownDocumentLayout::class.java)
    }

    private fun viewModel() = PrivacyPolicyViewModel(
        source = source,
        navigator = navigator,
    )

    private fun PrivacyPolicyViewModel.content() = screen.state.value as PrivacyPolicyScreenState.Content

    private companion object {
        const val WEBSITE = "https://example.org/privacy"
    }
}
