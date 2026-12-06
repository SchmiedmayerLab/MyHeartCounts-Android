//
// This source file is part of the My Heart Counts Android open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package edu.stanford.myheartcounts.timedtest

import com.google.common.truth.Truth.assertThat
import edu.stanford.myheartcounts.account.HeightInCmKey
import edu.stanford.myheartcounts.notification.PermissionChecker
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runTest
import org.grovealliance.account.AccountDetails
import org.grovealliance.account.FakeAccount
import org.grovealliance.core.time.FakeTimeProvider
import org.grovealliance.storage.local.InMemoryKeyValueStorage
import org.junit.Test
import java.time.Duration
import java.time.Instant
import kotlin.time.Duration.Companion.seconds

@OptIn(ExperimentalCoroutinesApi::class)
class TimedTestControllerTest {

    private val start = Instant.parse("2026-01-01T09:00:00Z")
    private var hasPermission = true

    private val timeProvider = FakeTimeProvider().apply { setNow(instant = start) }
    private val account = FakeAccount().apply {
        supplyUserDetails(details = AccountDetails().apply { this[HeightInCmKey::class] = 170.0 })
    }
    private val stepCounter = FakeStepCounter()
    private val storage = TimedTestStorageImpl(storage = InMemoryKeyValueStorage())
    private val foreground = FakeTimedTestForeground()
    private val alert = FakeTimedTestAlert()
    private val taskCompleter = FakeTimedTestTaskCompleter()
    private val uploader = FakeTimedTestResultUploader()

    @Test
    fun `measures the steps taken until the time is up`() = runTest(UnconfinedTestDispatcher()) {
        // given
        val controller = controller()
        stepCounter.setReading(
            reading = StepReadingFixtures.create(
                total = 1_000,
                measuredAt = start.minusSeconds(60),
            ),
        )
        controller.startWalk()

        // when
        stepCounter.setReading(
            reading = StepReadingFixtures.create(
                total = 1_600,
                measuredAt = start.plusSeconds(300),
            ),
        )
        advance(duration = Duration.ofMinutes(6))
        stepCounter.setReading(
            reading = StepReadingFixtures.create(
                total = 1_650,
                measuredAt = start.plusSeconds(361),
            ),
        )
        advance(duration = Duration.ofSeconds(1))

        // then
        val result = (controller.currentState as TimedTestState.Finished).result
        assertThat(result.steps).isEqualTo(600)
        assertThat(result.distanceInMeters).isWithin(0.01).of(600 * 0.414 * 1.7)
        assertThat(result.distanceMethod).isEqualTo(TimedTestDistanceMethod.Steps)
        assertThat(alert.signals).isEqualTo(1)
        assertThat(uploader.uploads).containsExactly(result)
        assertThat(taskCompleter.completions).containsExactly(TimedTestCompletion.NextMatchingTask)
        assertThat(storage.load()).isNull()
    }

    @Test
    fun `does not start without what a test needs`() = runTest(UnconfinedTestDispatcher()) {
        // given
        val controller = controller()

        // when
        hasPermission = false
        val withoutPermission = controller.startWalk()
        hasPermission = true
        stepCounter.setAvailable(isAvailable = false)
        val withoutCounter = controller.startWalk()
        stepCounter.setAvailable(isAvailable = true)
        account.supplyUserDetails(details = AccountDetails())
        val withoutHeight = controller.startWalk()

        // then
        assertThat(withoutPermission.exceptionOrNull()).isInstanceOf(TimedTestStartException.MissingPermission::class.java)
        assertThat(withoutCounter.exceptionOrNull()).isInstanceOf(TimedTestStartException.NoStepCounter::class.java)
        assertThat(withoutHeight.exceptionOrNull()).isInstanceOf(TimedTestStartException.MissingHeight::class.java)
        assertThat(controller.currentState).isEqualTo(TimedTestState.Idle)
    }

    @Test
    fun `runs one test at a time`() = runTest(UnconfinedTestDispatcher()) {
        // given
        val controller = controller()
        controller.startWalk()

        // when
        val second = controller.startWalk()

        // then
        assertThat(second.exceptionOrNull()).isInstanceOf(TimedTestStartException.AlreadyRunning::class.java)
        controller.discard()
    }

    @Test
    fun `continues a saved test once the app is open`() = runTest(UnconfinedTestDispatcher()) {
        // given
        val saved = savedTest(savedAt = start.plusSeconds(60))
        timeProvider.setNow(instant = start.plusSeconds(120))
        foreground.setOpen(isOpen = false)
        val controller = controller()

        // when
        controller.configure()
        val stateInBackground = controller.currentState
        foreground.setOpen(isOpen = true)

        // then
        assertThat(stateInBackground).isEqualTo(TimedTestState.Idle)
        assertThat(controller.currentState).isEqualTo(
            TimedTestState.Running(
                test = saved,
                isRecovered = true,
            ),
        )
        assertThat(foreground.starts).isEqualTo(1)
        controller.discard()
    }

    @Test
    fun `interrupts a saved test that was not measured to its end`() = runTest(UnconfinedTestDispatcher()) {
        // given
        val saved = savedTest(savedAt = start.plusSeconds(60))
        timeProvider.setNow(instant = start.plusSeconds(600))
        val controller = controller()

        // when
        controller.configure()

        // then
        assertThat(controller.currentState).isEqualTo(
            TimedTestState.Interrupted(
                test = saved,
                isRecovered = true,
            ),
        )
        assertThat(taskCompleter.completions).isEmpty()
        assertThat(uploader.uploads).isEmpty()
        assertThat(storage.load()).isNull()
    }

    @Test
    fun `interrupts a saved test after the device restarted`() = runTest(UnconfinedTestDispatcher()) {
        // given
        savedTest(savedAt = start.plusSeconds(60))
        timeProvider.setNow(instant = start.plusSeconds(120))
        stepCounter.setSession(session = 2)
        val controller = controller()

        // when
        controller.configure()

        // then
        assertThat(controller.currentState).isInstanceOf(TimedTestState.Interrupted::class.java)
    }

    @Test
    fun `uploads a finished test left behind by an earlier launch`() = runTest(UnconfinedTestDispatcher()) {
        // given
        val saved = savedTest(savedAt = start.plusSeconds(360))
        timeProvider.setNow(instant = start.plusSeconds(3_600))
        foreground.setOpen(isOpen = false)
        val controller = controller()

        // when
        controller.configure()

        // then
        assertThat(uploader.uploads.map { it.id }).containsExactly(saved.id)
        assertThat(uploader.uploads.single().steps).isEqualTo(500)
        assertThat(storage.load()).isNull()
    }

    @Test
    fun `keeps a finished test until it was uploaded, but completes its task only once`() = runTest(UnconfinedTestDispatcher()) {
        // given
        val saved = savedTest(savedAt = start.plusSeconds(360))
        uploader.setResult(result = Result.failure(IllegalStateException()))

        // when
        controller().configure()
        controller().configure()

        // then
        assertThat(storage.load()).isEqualTo(saved.copy(completion = TimedTestCompletion.None))
        assertThat(taskCompleter.completions)
            .containsExactly(TimedTestCompletion.NextMatchingTask, TimedTestCompletion.None)
            .inOrder()
    }

    @Test
    fun `discarding a test leaves nothing behind`() = runTest(UnconfinedTestDispatcher()) {
        // given
        val controller = controller()
        controller.startWalk()

        // when
        controller.discard()
        advance(duration = Duration.ofMinutes(7))

        // then
        assertThat(controller.currentState).isEqualTo(TimedTestState.Idle)
        assertThat(storage.load()).isNull()
        assertThat(uploader.uploads).isEmpty()
        assertThat(alert.signals).isEqualTo(0)
    }

    private fun savedTest(savedAt: Instant) = ActiveTimedTestFixtures.create(
        start = start,
        savedAt = savedAt,
        firstReading = 1_000,
        lastReading = 1_500,
    ).also { storage.save(test = it) }

    private fun TimedTestController.startWalk() = start(
        test = TimedTestResultFixtures.sixMinuteWalk,
        completion = TimedTestCompletion.NextMatchingTask,
    )

    /**
     * Moves both the clock and the coroutines' time ahead by [duration], a second at a time.
     */
    private fun TestScope.advance(duration: Duration) {
        repeat(duration.seconds.toInt()) {
            timeProvider.advanceBy(duration = Duration.ofSeconds(1))
            advanceTimeBy(delayTime = 1.seconds)
        }
        testScheduler.runCurrent()
    }

    private fun TestScope.controller() = TimedTestControllerImpl(
        account = account,
        permissionChecker = object : PermissionChecker {
            override fun isPermissionGranted(permission: String) = hasPermission
        },
        stepCounter = stepCounter,
        distanceStrategy = StepsDistanceStrategy(),
        storage = storage,
        foreground = foreground,
        alert = alert,
        taskCompleter = taskCompleter,
        uploader = uploader,
        timeProvider = timeProvider,
        scope = backgroundScope,
    )
}
