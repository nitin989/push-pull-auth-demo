package com.example.pushpullauth.notifications

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.example.pushpullauth.Constants
import com.example.pushpullauth.MainActivity
import com.example.pushpullauth.R
import com.example.pushpullauth.network.Challenge

object Notifications {

    fun ensureChannel(context: Context) {
        val channel = NotificationChannel(
            Constants.NOTIFICATION_CHANNEL_ID,
            "Security challenges",
            NotificationManager.IMPORTANCE_HIGH,
        ).apply {
            description = "Approval requests for sensitive account actions"
        }
        context.getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
    }

    /** True whenever the OS would actually deliver a notification to the user right now. */
    fun areNotificationsEnabled(context: Context): Boolean =
        NotificationManagerCompat.from(context).areNotificationsEnabled()

    fun showChallengeNotification(context: Context, challenge: Challenge) {
        val deepLinkUri = Uri.parse(
            "${Constants.DEEP_LINK_SCHEME}://${Constants.DEEP_LINK_HOST}/${challenge.id}?source=push"
        )
        val intent = Intent(Intent.ACTION_VIEW, deepLinkUri, context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }

        val pendingIntent = PendingIntent.getActivity(
            context,
            challenge.id.hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val notification = NotificationCompat.Builder(context, Constants.NOTIFICATION_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle("Did you try to replace your card?")
            .setContentText("Tap to confirm it was you.")
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_MESSAGE)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        NotificationManagerCompat.from(context).notify(Constants.NOTIFICATION_ID, notification)
    }
}
