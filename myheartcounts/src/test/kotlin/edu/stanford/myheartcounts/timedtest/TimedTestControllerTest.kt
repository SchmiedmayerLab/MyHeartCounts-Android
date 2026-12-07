//
// This source file is part of the My Heart Counts Android open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package edu.stanford.myheartcounts.timedtest

import android.Manifest
import com.google.common.truth.Truth.assertThat
import edu.stanford.myheartcounts.account.HeightInCmKey
import edu.stanford.myheartcounts.featureflag.FakeFeatureFlags
import edu.stanford.myheartcounts.featureflag.FeatureFlag
import edu.stanford.myheartcounts.notification.FakePermissionChecker
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runTest
import org.grovealliance.account.AccountDetails
import org.grovealliance.account.FakeAccount
import org.grovealliance.core.foundation.FakeTimeProvider
import org.grovealliance.storage.local.InMemoryKeyValueStorage
import org.junit.Test
import java.time.Duration
import java.time.Instant
import kotlin.time.Duration.Companion.seconds

@OptIn(ExperimentalCoroutinesApi::class)
class TimedTestControllerTest {

    private val start = Instant.parse("2026-01-01T09:00:00Z")

    private val timeProvider = FakeTimeProvider().apply { setNow(instant = start) }
    private val account = FakeAccount().apply {
        supplyUserDetails(details = AccountDetails().apply { this[HeightInCmKey::class] = 170.0 })
    }
    private val permissionChecker = FakePermissionChecker()
    private val stepCounter = FakeStepCounter()
    private val storage = TimedTestStorageImpl(storage = InMemoryKeyValueStorage())
    private val foreground = FakeTimedTestForeground()
    private val alert = FakeTimedTestAlert()
    private val taskCompleter = FakeTimedTestTaskCompleter()
    private val uploader = FakeTimedTestResultUploader()
    private val locationTracker = FakeLocationTracker()
    private val featureFlags = FakeFeatureFlags()

    @Test
    fun `measures the distance by GPS while it is enabled and allowed`() = runTest(UnconfinedTestDispatcher()) {
        // given
        enableGps()
        val controller = controller()
        controller.startWalk()

        // when
        for (index in 0..35) {
            locationTracker.setFix(
                fix = LocationFixFixtures.create(
                    latitude = 37.4275 + index * GPS_STEP,
                    measuredAt = start.plusSeconds(index * 10L),
                ),
            )
            advance(duration = Duration.ofSeconds(10))
        }
        advance(duration = Duration.ofSeconds(11))

        // then
        val result = (controller.currentState as TimedTestState.Finished).result
        assertThat(result.distanceMethod).isEqualTo(TimedTestDistanceMethod.Gps)
        // Positions until 5:50, scaled to the whole six minutes.
        assertThat(result.distanceInMeters).isWithin(1.0).of(360 * LocationFixFixtures.METERS_PER_LATITUDE_STEP)
    }

    @Test
    fun `estimates the distance from the steps when GPS couldn't measure it`() = runTest(UnconfinedTestDispatcher()) {
        // given
        enableGps()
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
        advance(duration = Duration.ofMinutes(6).plusSeconds(11))

        // then
        val result = (controller.currentState as TimedTestState.Finished).result
        assertThat(result.distanceMethod).isEqualTo(TimedTestDistanceMethod.Steps)
        assertThat(result.distanceInMeters).isWithin(0.01).of(600 * 0.414 * 1.7)
    }

    @Test
    fun `continues a GPS test by its steps once location is no longer allowed`() = runTest(UnconfinedTestDispatcher()) {
        // given
        enableGps()
        listOf(Manifest.permission.ACCESS_COARSE_LOCATION, Manifest.permission.ACCESS_FINE_LOCATION).forEach {
            permissionChecker.setGranted(
                permission = it,
                isGranted = false,
            )
        }
        val saved = ActiveTimedTestFixtures.create(
            start = start,
            distanceMethod = TimedTestDistanceMethod.Gps,
            savedAt = start.plusSeconds(60),
        ).also { storage.save(test = it) }
        timeProvider.setNow(instant = start.plusSeconds(120))
        val controller = controller()

        // when
        controller.configure()

        // then
        assertThat(controller.currentState).isEqualTo(
            TimedTestState.Running(
                test = saved.copy(distanceMethod = TimedTestDistanceMethod.Steps),
                isRecovered = true,
            ),
        )
        assertThat(controller.missingDistancePermissions).isNotEmpty()
        controller.discard()
    }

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
        assertThat(taskCompleter.completions).containsExactly(taskCompleter.nextMatchingTask)
        assertThat(storage.load()).isNull()
        assertThat(storage.pendingResults()).isEmpty()
    }

    @Test
    fun `does not start without what a test needs`() = runTest(UnconfinedTestDispatcher()) {
        // given
        val controller = controller()

        // when
        permissionChecker.setGranted(
            permission = Manifest.permission.ACTIVITY_RECOGNITION,
            isGranted = false,
        )
        val withoutPermission = controller.startWalk()
        permissionChecker.setGranted(
            permission = Manifest.permission.ACTIVITY_RECOGNITION,
            isGranted = true,
        )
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
    fun `interrupts a test whose service cannot start`() = runTest(UnconfinedTestDispatcher()) {
        // given
        val controller = controller()
        foreground.setStartResult(result = Result.failure(IllegalStateException()))

        // when
        controller.startWalk()

        // then
        val state = controller.currentState as TimedTestState.Interrupted
        assertThat(state.isRecovered).isFalse()
        assertThat(storage.load()).isNull()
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
    fun `interrupts a saved test whose last seconds were not measured`() = runTest(UnconfinedTestDispatcher()) {
        // given
        savedTest(savedAt = start.plusSeconds(359))
        timeProvider.setNow(instant = start.plusSeconds(600))
        val controller = controller()

        // when
        controller.configure()

        // then
        assertThat(controller.currentState).isInstanceOf(TimedTestState.Interrupted::class.java)
        assertThat(uploader.uploads).isEmpty()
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
        assertThat(storage.pendingResults()).isEmpty()
    }

    @Test
    fun `keeps a result until it was uploaded, but completes its task only once`() = runTest(UnconfinedTestDispatcher()) {
        // given
        val saved = savedTest(savedAt = start.plusSeconds(360))
        uploader.setResult(result = Result.failure(IllegalStateException()))

        // when
        controller().configure()
        controller().configure()

        // then
        assertThat(storage.load()).isNull()
        assertThat(storage.pendingResults().map { it.id }).containsExactly(saved.id)
        assertThat(uploader.uploads.map { it.id }).containsExactly(saved.id, saved.id)
        assertThat(taskCompleter.completions).containsExactly(taskCompleter.nextMatchingTask)
    }

    @Test
    fun `keeps a result not uploaded yet when another test starts`() = runTest(UnconfinedTestDispatcher()) {
        // given
        uploader.setResult(result = Result.failure(IllegalStateException()))
        val controller = controller()
        controller.startWalk()
        advance(duration = Duration.ofMinutes(6))
        advance(duration = Duration.ofSeconds(10))
        val first = (controller.currentState as TimedTestState.Finished).result

        // when
        controller.startWalk()
        uploader.setResult(result = Result.success(Unit))
        controller().configure()

        // then
        assertThat(uploader.uploads.map { it.id }).containsExactly(first.id, first.id)
        assertThat(storage.pendingResults()).isEmpty()
        controller.discard()
    }

    @Test
    fun `keeps a finished test whose task could not be completed`() = runTest(UnconfinedTestDispatcher()) {
        // given
        val saved = savedTest(savedAt = start.plusSeconds(360))
        taskCompleter.setResult(result = Result.failure(IllegalStateException()))

        // when
        controller().configure()
        taskCompleter.setResult(result = Result.success(Unit))
        controller().configure()

        // then
        assertThat(taskCompleter.completions)
            .containsExactly(taskCompleter.nextMatchingTask, taskCompleter.nextMatchingTask)
        // Only the first launch looked for the next matching task; the second completed the same one.
        assertThat(taskCompleter.resolutions)
            .containsExactly(TimedTestCompletion.NextMatchingTask, taskCompleter.nextMatchingTask)
            .inOrder()
        assertThat(uploader.uploads.map { it.id }).contains(saved.id)
        assertThat(storage.load()).isNull()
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

    @Test
    fun `discarding cancels an upload in progress`() = runTest(UnconfinedTestDispatcher()) {
        // given
        savedTest(savedAt = start.plusSeconds(360))
        uploader.setPaused(isPaused = true)
        val controller = controller()
        controller.configure()

        // when
        controller.discard()
        uploader.setPaused(isPaused = false)

        // then
        assertThat(uploader.uploads).isEmpty()
        assertThat(storage.load()).isNull()
        assertThat(storage.pendingResults()).isEmpty()
    }

    private fun savedTest(savedAt: Instant) = ActiveTimedTestFixtures.create(
        start = start,
        savedAt = savedAt,
        firstReading = 1_000,
        lastReading = 1_500,
    ).also { storage.save(test = it) }

    private fun enableGps() = featureFlags.setEnabled(
        flag = FeatureFlag.GpsWalkTestDistance,
        enabled = true,
    )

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
        permissionChecker = permissionChecker,
        stepCounter = stepCounter,
        distanceStrategies = listOf(
            GpsDistanceStrategy(
                tracker = locationTracker,
                permissionChecker = permissionChecker,
                featureFlags = featureFlags,
            ),
            StepsDistanceStrategy(),
        ),
        storage = storage,
        foreground = foreground,
        alert = alert,
        taskCompleter = taskCompleter,
        uploader = uploader,
        timeProvider = timeProvider,
        scope = backgroundScope,
    )

    private companion object {
        const val GPS_STEP = 0.0001
    }
}
