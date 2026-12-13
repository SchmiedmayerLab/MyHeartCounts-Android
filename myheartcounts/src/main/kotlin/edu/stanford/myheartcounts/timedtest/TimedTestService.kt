//
// This source file is part of the My Heart Counts Android open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package edu.stanford.myheartcounts.timedtest

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import edu.stanford.myheartcounts.BuildInfo
import edu.stanford.myheartcounts.MHCColors
import edu.stanford.myheartcounts.MHCDrawables
import edu.stanford.myheartcounts.MHCStrings
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import org.grovealliance.core.coroutines.Concurrency
import org.grovealliance.core.dependency
import org.grovealliance.core.foundation.TimeProvider
import java.time.Duration

/**
 * Keeps the app and the device's processor running during a timed test, showing the remaining time
 * in a notification. Stops itself once the [TimedTestController] has no test in progress.
 */
class TimedTestService : Service() {

    private val controller by dependency<TimedTestController>()
    private val timeProvider by dependency<TimeProvider>()
    private val buildInfo by dependency<BuildInfo>()
    private val concurrency by dependency<Concurrency>()
    private val scope by lazy { concurrency.mainCoroutineScope() }
    private val wakeLock by lazy {
        getSystemService(PowerManager::class.java).newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, WAKE_LOCK_TAG)
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val test = (controller.state.value as? TimedTestState.Running)?.test
        createChannel()
        ServiceCompat.startForeground(
            this,
            NOTIFICATION_ID,
            notification(test = test),
            serviceType(test = test),
        )
        test?.let {
            wakeLock.acquire(Duration.between(timeProvider.nowInstant(), it.end).plus(WAKE_LOCK_MARGIN).toMillis())
        }
        scope.launch {
            controller.state.first { it !is TimedTestState.Running && it !is TimedTestState.Finishing }
            ServiceCompat.stopForeground(this@TimedTestService, ServiceCompat.STOP_FOREGROUND_REMOVE)
            stopSelf()
        }
        return START_NOT_STICKY
    }

    override fun onDestroy() {
        scope.cancel()
        if (wakeLock.isHeld) wakeLock.release()
        super.onDestroy()
    }

    /**
     * The types the service runs as: a health service, which also reads the location while [test]
     * measures its distance by GPS. The health type only exists from Android 14 on; before, the
     * service has no type unless it reads the location.
     */
    private fun serviceType(test: ActiveTimedTest?): Int {
        val usesLocation = test?.distanceMethod == TimedTestDistanceMethod.Gps
        val location = if (usesLocation) ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION else 0
        val health = if (buildInfo.sdkInt >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) ServiceInfo.FOREGROUND_SERVICE_TYPE_HEALTH else 0
        return health or location
    }

    private fun createChannel() {
        getSystemService(NotificationManager::class.java).createNotificationChannel(
            NotificationChannel(
                getString(MHCStrings.timed_test_notification_channel_id),
                getString(MHCStrings.timed_test_notification_channel_name),
                NotificationManager.IMPORTANCE_LOW,
            ).apply {
                description = getString(MHCStrings.timed_test_notification_channel_description)
            },
        )
    }

    private fun notification(test: ActiveTimedTest?): Notification =
        NotificationCompat.Builder(this, getString(MHCStrings.timed_test_notification_channel_id))
            .setSmallIcon(MHCDrawables.ic_notification)
            .setColor(ContextCompat.getColor(this, MHCColors.notification_accent))
            .setContentTitle(getString(MHCStrings.timed_test_notification_title))
            .setContentText(getString(MHCStrings.timed_test_notification_text))
            .setContentIntent(openIntent())
            .setOngoing(true)
            .apply {
                test?.let {
                    setWhen(it.end.toEpochMilli())
                    setUsesChronometer(true)
                    setChronometerCountDown(true)
                }
            }
            .build()

    private fun openIntent(): PendingIntent? =
        packageManager.getLaunchIntentForPackage(packageName)?.let {
            PendingIntent.getActivity(this, 0, it, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        }

    private companion object {
        const val NOTIFICATION_ID = 6_012
        const val WAKE_LOCK_TAG = "MyHeartCounts:TimedTest"
        val WAKE_LOCK_MARGIN: Duration = Duration.ofMinutes(1)
    }
}
