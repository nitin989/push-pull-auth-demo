package com.example.pushpullauth.work

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.pushpullauth.Constants
import com.example.pushpullauth.data.AppPreferences
import com.example.pushpullauth.network.ApiClient
import com.example.pushpullauth.notifications.Notifications
import java.util.concurrent.TimeUnit

/**
 * Stands in for a real push service (FCM). WorkManager's PeriodicWorkRequest has a hard
 * 15-minute minimum interval, which is too slow for this demo's ~10-15s expectation, so this
 * worker reschedules itself as a fresh OneTimeWorkRequest at the end of every run
 * (enqueueUniqueWork + REPLACE). In production this whole class disappears — the backend
 * pushes via FCM instead of the device polling for work. See README "Real-world swap points".
 */
class PollWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        try {
            val userId = AppPreferences.sessionUserId
            val challenge = if (userId != null) ApiClient.getPending(userId) else null
            if (challenge != null) {
                val alreadyNotified = AppPreferences.lastNotifiedChallengeId == challenge.id
                if (!alreadyNotified && Notifications.areNotificationsEnabled(applicationContext)) {
                    Notifications.showChallengeNotification(applicationContext, challenge)
                    AppPreferences.lastNotifiedChallengeId = challenge.id
                }
                // Notifications disabled: do nothing. The challenge just sits pending,
                // simulating a push notification that silently failed to deliver.
            } else {
                AppPreferences.lastNotifiedChallengeId = null
            }
        } catch (_: Exception) {
            // Network hiccup - the next poll will simply try again.
        }

        scheduleNext(applicationContext)
        return Result.success()
    }

    companion object {
        fun start(context: Context) {
            scheduleNext(context, initialDelaySeconds = 0)
        }

        fun scheduleNext(context: Context, initialDelaySeconds: Long = Constants.POLL_INTERVAL_SECONDS) {
            val request = OneTimeWorkRequestBuilder<PollWorker>()
                .setInitialDelay(initialDelaySeconds, TimeUnit.SECONDS)
                .build()

            WorkManager.getInstance(context).enqueueUniqueWork(
                Constants.POLL_WORK_NAME,
                ExistingWorkPolicy.REPLACE,
                request,
            )
        }
    }
}
