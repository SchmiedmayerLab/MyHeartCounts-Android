//
// This source file is part of the My Heart Counts Android open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package edu.stanford.myheartcounts.task

import edu.stanford.myheartcounts.MHCStrings
import edu.stanford.myheartcounts.navigation.MHCRoute
import edu.stanford.myheartcounts.navigation.NavigationEvent
import edu.stanford.myheartcounts.navigation.Navigator
import edu.stanford.myheartcounts.study.StudyArticleSource
import edu.stanford.myheartcounts.ui.ArticleMapper
import kotlinx.coroutines.CompletableDeferred
import org.grovealliance.core.logging.groveLogger
import org.grovealliance.markdown.MarkdownDocument
import org.grovealliance.scheduler.Event
import org.grovealliance.scheduler.Scheduler
import org.grovealliance.study.ScheduledTaskAction
import org.grovealliance.study.ScheduledTaskActionKey
import org.grovealliance.ui.MutableGroveScaffoldState
import org.grovealliance.ui.StringResource
import org.grovealliance.ui.groveAppBar
import org.grovealliance.ui.showErrorToast

/**
 * Performs the action of a scheduled event: presents its article, questionnaire or electrocardiogram
 * and, when asked to, completes the event once the participant has done what it asks. Also performs
 * the tasks a participant may start at any time.
 */
interface EventPerformer {
    /**
     * Performs [event]'s action on the screen of [scaffoldState], completing [event] when
     * [completesEvent] is set and the participant finished the action. Presenting an article
     * finishes it; a questionnaire is finished once submitted, and an electrocardiogram once the
     * participant marks it as complete.
     *
     * Suspends until an article is shown, and returns once a questionnaire or electrocardiogram is
     * opened. When an article cannot be loaded, an error toast is shown on [scaffoldState] and
     * [event] is left open.
     */
    suspend fun perform(
        event: Event,
        completesEvent: Boolean,
        scaffoldState: MutableGroveScaffoldState,
    )

    /**
     * Opens [task]. Once the participant completed it, the event that [CompletableEventSource] finds
     * for it is completed. The timed tests are not offered yet.
     */
    fun performAlwaysAvailable(task: AlwaysAvailableTask)
}

/**
 * Presents articles as a bottom sheet on the calling screen, questionnaires on their own
 * [MHCRoute.Questionnaire] screen and electrocardiograms on their own [MHCRoute.Electrocardiogram]
 * screen.
 */
class EventPerformerImpl(
    private val articleSource: StudyArticleSource,
    private val articleMapper: ArticleMapper,
    private val navigator: Navigator,
    private val requestMapper: QuestionnaireRequestMapper,
    private val scheduler: Scheduler,
) : EventPerformer {
    private val logger by groveLogger()

    override suspend fun perform(
        event: Event,
        completesEvent: Boolean,
        scaffoldState: MutableGroveScaffoldState,
    ) {
        val didFinish = when (val action = event.task.context[ScheduledTaskActionKey]) {
            is ScheduledTaskAction.PresentInformational -> readArticle(event = event, scaffoldState = scaffoldState)
            is ScheduledTaskAction.AnswerQuestionnaire -> answerQuestionnaire(event = event, completesEvent = completesEvent)
            is ScheduledTaskAction.PerformCustomActiveTask -> performActiveTask(
                event = event,
                action = action,
                completesEvent = completesEvent,
            )
            else -> {
                logger.w { "The task ${event.task.id} cannot be performed." }
                false
            }
        }
        if (didFinish && completesEvent) {
            scheduler.complete(event = event)
                .onFailure { logger.e(it) { "Failed to complete ${event.task.id}" } }
        }
    }

    override fun performAlwaysAvailable(task: AlwaysAvailableTask) {
        when (task) {
            AlwaysAvailableTask.ELECTROCARDIOGRAM -> openElectrocardiogram(request = ElectrocardiogramRequest.AlwaysAvailable)
            AlwaysAvailableTask.SIX_MINUTE_WALK, AlwaysAvailableTask.TWELVE_MINUTE_RUN ->
                logger.i { "The always-available task $task cannot be performed yet." }
        }
    }

    /**
     * Presents the article of [event], returning once its sheet is shown, or `false` when it cannot
     * be loaded.
     */
    private suspend fun readArticle(event: Event, scaffoldState: MutableGroveScaffoldState): Boolean {
        val document = articleSource.article(event)
            .onFailure { throwable ->
                logger.e(throwable) { "Failed to load the article of ${event.task.id}" }
                scaffoldState.showErrorToast(message = StringResource(MHCStrings.task_article_error))
            }
            .getOrNull() ?: return false
        val displayed = CompletableDeferred<Unit>()
        scaffoldState.showBottomSheet(
            sheet = articleSheet(
                document = document,
                scaffoldState = scaffoldState,
                onDisplayed = { displayed.complete(Unit) },
            ),
        )
        displayed.await()
        return true
    }

    private fun articleSheet(
        document: MarkdownDocument,
        scaffoldState: MutableGroveScaffoldState,
        onDisplayed: () -> Unit,
    ) = articleMapper.map(
        appBar = groveAppBar {
            close { scaffoldState.dismissBottomSheet() }
        },
        document = document,
        onDisplayed = onDisplayed,
    )

    /**
     * Opens the questionnaire of [event], which completes [event] on submit when [completesEvent]
     * is set. Returns `false`: nothing is finished yet.
     */
    private fun answerQuestionnaire(event: Event, completesEvent: Boolean): Boolean {
        val request = QuestionnaireRequest.ScheduledEvent(
            taskId = event.task.id,
            occurrenceStartMillis = event.occurrence.start.toEpochMilli(),
            completesEvent = completesEvent,
        )
        navigator.push(
            event = NavigationEvent.NavigateTo(
                route = MHCRoute.Questionnaire(questionnaireId = requestMapper.mapId(request = request)),
            ),
        )
        return false
    }

    /**
     * Opens the custom active task of [action], which completes [event] once the participant marks it
     * as complete when [completesEvent] is set. Returns `false`: nothing is finished yet.
     */
    private fun performActiveTask(
        event: Event,
        action: ScheduledTaskAction.PerformCustomActiveTask,
        completesEvent: Boolean,
    ): Boolean {
        when (action.component.activeTask.identifier) {
            AlwaysAvailableTask.ECG_IDENTIFIER -> openElectrocardiogram(
                request = ElectrocardiogramRequest.ScheduledEvent(
                    taskId = event.task.id,
                    occurrenceStartMillis = event.occurrence.start.toEpochMilli(),
                    completesEvent = completesEvent,
                ),
            )
            else -> logger.w { "The active task ${action.component.activeTask.identifier} cannot be performed." }
        }
        return false
    }

    private fun openElectrocardiogram(request: ElectrocardiogramRequest) {
        navigator.push(event = NavigationEvent.NavigateTo(route = MHCRoute.Electrocardiogram(request = request)))
    }
}
