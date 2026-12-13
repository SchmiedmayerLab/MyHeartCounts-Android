//
// This source file is part of the My Heart Counts Android open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package edu.stanford.myheartcounts.timedtest

import android.Manifest
import edu.stanford.myheartcounts.account.heightInCm
import edu.stanford.myheartcounts.notification.PermissionChecker
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancelChildren
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.flow.updateAndGet
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import org.grovealliance.account.Account
import org.grovealliance.core.Module
import org.grovealliance.core.coroutines.runCatchingAsync
import org.grovealliance.core.foundation.TimeProvider
import org.grovealliance.core.logging.groveLogger
import org.grovealliance.studydefinition.TimedWalkingTestConfiguration
import java.time.Duration
import java.time.Instant
import java.util.UUID

/**
 * Runs timed walking and running tests, one at a time. A test keeps running while the app is in the
 * background and continues after the app was closed. Finishing a test completes its scheduled task.
 */
interface TimedTestController : Module {

    /**
     * What the current or most recent test is doing.
     */
    val state: StateFlow<TimedTestState>

    /**
     * The current [state].
     */
    val currentState: TimedTestState

    /**
     * Permissions not granted yet that would let the next test measure its distance more precisely,
     * to be requested together, or none when no more precise method is enabled.
     */
    val missingDistancePermissions: List<String>

    /**
     * Starts [test], which completes the task of [completion] once finished. Fails with a
     * [TimedTestStartException] when it cannot start.
     */
    fun start(test: TimedWalkingTestConfiguration, completion: TimedTestCompletion): Result<Unit>

    /**
     * Forgets how the most recent test ended. Does nothing while a test is in progress.
     */
    fun dismiss()

    /**
     * Ends any test in progress without a result and forgets the most recent one, along with the
     * results not uploaded yet. Safe to call from any thread.
     */
    suspend fun discard()
}

/**
 * The state of a [TimedTestController].
 */
sealed interface TimedTestState {

    /**
     * There is no test.
     */
    data object Idle : TimedTestState

    /**
     * [test] is in progress. [isRecovered] when it continued after the app was closed.
     */
    data class Running(val test: ActiveTimedTest, val isRecovered: Boolean) : TimedTestState

    /**
     * The time of [test] is up and its last steps are being counted.
     */
    data class Finishing(val test: ActiveTimedTest) : TimedTestState

    /**
     * The test ended with [result].
     */
    data class Finished(val result: TimedTestResult) : TimedTestState

    /**
     * [test] could not be measured to its end, so it has no result. [isRecovered] when that was
     * because the app had been closed.
     */
    data class Interrupted(val test: ActiveTimedTest, val isRecovered: Boolean) : TimedTestState
}

/**
 * Why a timed test could not start.
 */
sealed class TimedTestStartException(message: String) : Exception(message) {

    /**
     * Another test is in progress.
     */
    class AlreadyRunning : TimedTestStartException("Another timed test is in progress.")

    /**
     * The device cannot count steps.
     */
    class NoStepCounter : TimedTestStartException("The device has no step counter.")

    /**
     * The participant has not allowed the app to recognize their activity.
     */
    class MissingPermission : TimedTestStartException("The activity recognition permission is missing.")

    /**
     * The participant's height is unknown.
     */
    class MissingHeight : TimedTestStartException("The participant's height is unknown.")
}

/**
 * Default [TimedTestController] implementation.
 *
 * A test measures its distance with the first of [distanceStrategies] that is enabled and has its
 * permissions, and keeps that method when it continues after the app was closed, unless the method
 * can no longer be used then. The last of [distanceStrategies] must always give a distance; it is
 * used whenever the chosen one couldn't measure reliably.
 */
@Suppress("detekt:LongParameterList")
class TimedTestControllerImpl(
    private val account: Account,
    private val permissionChecker: PermissionChecker,
    private val stepCounter: StepCounter,
    private val distanceStrategies: List<TimedTestDistanceStrategy>,
    private val storage: TimedTestStorage,
    private val foreground: TimedTestForeground,
    private val alert: TimedTestAlert,
    private val taskCompleter: TimedTestTaskCompleter,
    private val uploader: TimedTestResultUploader,
    private val timeProvider: TimeProvider,
    private val scope: CoroutineScope,
) : TimedTestController {
    private val logger by groveLogger()
    private val mutableState = MutableStateFlow<TimedTestState>(TimedTestState.Idle)
    private var job: Job? = null

    // Completing tasks and uploading results outlives the test it belongs to, so that starting
    // another test cancels neither; only discarding does.
    private val conclusions = SupervisorJob(parent = scope.coroutineContext[Job])

    override val state: StateFlow<TimedTestState> = mutableState.asStateFlow()

    override val currentState: TimedTestState get() = state.value

    override val missingDistancePermissions: List<String>
        get() = distanceStrategies.firstOrNull { it.isEnabled }?.missingPermissions.orEmpty()

    private val fallbackStrategy: TimedTestDistanceStrategy get() = distanceStrategies.last()

    private val usableStrategy: TimedTestDistanceStrategy
        get() = distanceStrategies.firstOrNull { it.isEnabled && it.missingPermissions.isEmpty() } ?: fallbackStrategy

    private val hasPermission: Boolean
        get() = permissionChecker.isPermissionGranted(permission = Manifest.permission.ACTIVITY_RECOGNITION)

    override fun configure() {
        val pending = storage.pendingResults()
        if (pending.isNotEmpty()) {
            scope.launch(conclusions) {
                account.details.first { it != null }
                pending.forEach { upload(result = it) }
            }
        }
        val saved = storage.load() ?: return
        job = scope.launch { recover(test = saved) }
    }

    override fun start(test: TimedWalkingTestConfiguration, completion: TimedTestCompletion): Result<Unit> {
        val height = account.details.value?.heightInCm
        val current = mutableState.value
        val failure = when {
            current is TimedTestState.Running || current is TimedTestState.Finishing -> TimedTestStartException.AlreadyRunning()
            !stepCounter.isAvailable -> TimedTestStartException.NoStepCounter()
            !hasPermission -> TimedTestStartException.MissingPermission()
            height == null -> TimedTestStartException.MissingHeight()
            else -> null
        }
        if (failure != null || height == null) return Result.failure(failure ?: TimedTestStartException.MissingHeight())
        // A test saved earlier may still be waiting to continue; the new one takes its place.
        job?.cancel()
        val now = timeProvider.nowInstant()
        run(
            test = ActiveTimedTest(
                id = UUID.randomUUID(),
                test = test,
                completion = completion,
                start = now,
                distanceMethod = usableStrategy.method,
                heightInCm = height,
                counterSession = stepCounter.session,
                savedAt = now,
            ),
            isRecovered = false,
        )
        return Result.success(Unit)
    }

    override fun dismiss() {
        mutableState.update { state ->
            if (state is TimedTestState.Finished || state is TimedTestState.Interrupted) TimedTestState.Idle else state
        }
    }

    override suspend fun discard() {
        // Runs where the test runs, so that nothing it saves lands after the storage was cleared.
        scope.launch {
            job?.cancel()
            conclusions.cancelChildren()
            storage.clear()
            storage.clearPendingResults()
            mutableState.value = TimedTestState.Idle
        }.join()
    }

    /**
     * Picks up [test], saved by an earlier process: stores its result when it was measured to the
     * end, and otherwise continues it as soon as the app is opened, if there is time left.
     */
    private suspend fun recover(test: ActiveTimedTest) {
        account.details.first { it != null }
        if (test.savedAt >= test.end) {
            scope.launch(conclusions) {
                conclude(
                    test = test,
                    result = result(test = test),
                )
            }
            return
        }
        foreground.awaitForeground()
        val canContinue = timeProvider.nowInstant() < test.end && stepCounter.session == test.counterSession && hasPermission
        if (canContinue) {
            val strategy = strategy(test = test)
            val canMeasureDistance = strategy.isEnabled && strategy.missingPermissions.isEmpty()
            run(
                test = if (canMeasureDistance) test else test.copy(distanceMethod = fallbackStrategy.method),
                isRecovered = true,
            )
        } else {
            interrupt(
                test = test,
                isRecovered = true,
            )
        }
    }

    private fun run(test: ActiveTimedTest, isRecovered: Boolean) {
        storage.save(test = test)
        mutableState.value = TimedTestState.Running(
            test = test,
            isRecovered = isRecovered,
        )
        job = scope.launch {
            foreground.startService()
                .onSuccess { finish(test = measure(initial = test)) }
                .onFailure {
                    logger.e(it) { "The timed test cannot run in the foreground." }
                    interrupt(
                        test = test,
                        isRecovered = isRecovered,
                    )
                }
        }
    }

    /**
     * Counts the steps of [initial] until its time is up, saving the progress along the way.
     */
    private suspend fun measure(initial: ActiveTimedTest): ActiveTimedTest = coroutineScope {
        val test = MutableStateFlow(initial)
        val lastMeasured = MutableStateFlow(Instant.MIN)
        val readings = launch {
            stepCounter.readings.collect { reading ->
                test.update { it.with(reading = reading) }
                lastMeasured.value = reading.measuredAt
            }
        }
        val distance = launch { strategy(test = initial).measure(test = test) }
        while (timeProvider.nowInstant() < initial.end) {
            delay(minOf(SAVE_INTERVAL, Duration.between(timeProvider.nowInstant(), initial.end)).toMillis().coerceAtLeast(1))
            storage.save(test = test.updateAndGet { it.copy(savedAt = timeProvider.nowInstant()) })
        }
        distance.cancel()
        // Saved once the time is up, which tells a later launch that the test was measured to its end.
        storage.save(test = test.updateAndGet { it.copy(savedAt = timeProvider.nowInstant()) })
        alert.signalEnd()
        mutableState.value = TimedTestState.Finishing(test = test.value)
        // The sensor reports steps with a delay, so the last ones arrive after the test is over.
        withTimeoutOrNull(SENSOR_DELAY.toMillis()) { lastMeasured.first { it >= initial.end } }
        readings.cancel()
        test.value
    }

    private fun finish(test: ActiveTimedTest) {
        storage.save(test = test)
        val result = result(test = test)
        mutableState.value = TimedTestState.Finished(result = result)
        scope.launch(conclusions) {
            conclude(
                test = test,
                result = result,
            )
        }
    }

    private fun interrupt(test: ActiveTimedTest, isRecovered: Boolean) {
        storage.clear()
        mutableState.value = TimedTestState.Interrupted(
            test = test,
            isRecovered = isRecovered,
        )
    }

    /**
     * The result of [test], with the distance its method measured, or the fallback's distance when
     * that method couldn't measure it reliably.
     */
    private fun result(test: ActiveTimedTest): TimedTestResult {
        val measured = strategy(test = test).let { strategy ->
            strategy.distanceInMeters(test = test)?.let { it to strategy.method }
        }
        val (distance, method) = measured
            ?: (checkNotNull(fallbackStrategy.distanceInMeters(test = test)) to fallbackStrategy.method)
        return TimedTestResult(
            id = test.id,
            test = test.test,
            start = test.start,
            end = test.end,
            steps = test.steps,
            distanceInMeters = distance,
            distanceMethod = method,
        )
    }

    /**
     * The strategy of [test]'s distance method, or the fallback when no strategy implements it.
     */
    private fun strategy(test: ActiveTimedTest): TimedTestDistanceStrategy =
        distanceStrategies.firstOrNull { it.method == test.distanceMethod } ?: fallbackStrategy

    /**
     * Completes the task of [test] and uploads its [result]. The test stays saved until its task was
     * completed, and the result until it was uploaded, so that closing the app loses neither.
     */
    private suspend fun conclude(test: ActiveTimedTest, result: TimedTestResult) {
        storage.addPendingResult(result = result)
        completeTask(test = test)
            .onSuccess { if (storage.load()?.id == test.id) storage.clear() }
            .onFailure { logger.e(it) { "Completing the task of a timed test failed; retrying on the next launch." } }
        upload(result = result)
    }

    private suspend fun completeTask(test: ActiveTimedTest): Result<Unit> = runCatchingAsync {
        val task = taskCompleter.resolve(
            test = test.test,
            completion = test.completion,
        ) ?: return@runCatchingAsync
        // Saved before completing it, so that a later launch completes the same occurrence again,
        // which does nothing, rather than looking for the next one.
        if (storage.load()?.id == test.id) storage.save(test = test.copy(completion = task))
        taskCompleter.complete(task = task).getOrThrow()
    }

    private suspend fun upload(result: TimedTestResult) {
        uploader.upload(result = result)
            .onSuccess { storage.removePendingResult(id = result.id) }
            .onFailure { logger.e(it) { "Uploading a timed test result failed; retrying on the next launch." } }
    }

    private companion object {
        val SAVE_INTERVAL: Duration = Duration.ofSeconds(5)
        val SENSOR_DELAY: Duration = Duration.ofSeconds(10)
    }
}
