package com.exelyn.lyndex.utils

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationManagerCompat
import com.exelyn.lyndex.AppActivity
import com.exelyn.lyndex.R
import com.exelyn.lyndex.domain.model.PushNotification
import java.util.concurrent.ThreadLocalRandom

class Notifier(var context: Context) {
    private val channelId = context.packageName
    private val dmChannelId = "${context.packageName}.dm"
    private val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

    init {
        createNotificationChannel()
        createDirectMessageChannel()
    }

    fun showNotification(
        notification: PushNotification,
        accountId: String? = null
    ) {

        if (!NotificationManagerCompat.from(context).areNotificationsEnabled()) {
            return
        }

        val deepLinkIntent = Intent(
            context,
            AppActivity::class.java
        ).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra("navigation_destination", "push_notification")
            if (accountId != null) {
                putExtra("account_id", accountId)
            }
        }

        val pendingIntent = PendingIntent.getActivity(
            context,
            ThreadLocalRandom.current().nextInt(),
            deepLinkIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val extras = android.os.Bundle().apply {
            if (accountId != null) {
                putString("account_id", accountId)
            }
        }

        val notificationBuilder =
            Notification.Builder(context, channelId)

        val builtNotification =
            notificationBuilder
                .setExtras(extras)
                .setTicker(notification.body)
                .setWhen(System.currentTimeMillis())
                .setShowWhen(true)
                .setContentTitle(notification.title)
                .setContentText(notification.body)
                .setSmallIcon(R.drawable.ic_notification)
                .setContentIntent(pendingIntent)
                .setAutoCancel(true)
                .setCategory(Notification.CATEGORY_SOCIAL)
                .setOnlyAlertOnce(true)
                .setStyle(Notification.BigTextStyle().bigText(notification.body))
                .build()

        val notificationId =
            ThreadLocalRandom.current().nextInt()
        nm.notify(accountId, notificationId, builtNotification)
    }

    fun showDirectMessage(
        title: String,
        body: String,
        conversationId: String,
        unreadCount: Int,
        accountId: String? = null
    ) {
        if (!NotificationManagerCompat.from(context).areNotificationsEnabled()) return

        val deepLinkIntent = Intent(context, AppActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra("navigation_destination", "direct_message")
            putExtra("conversation_id", conversationId)
            if (accountId != null) putExtra("account_id", accountId)
        }
        val requestCode = conversationId.hashCode()
        val pendingIntent = PendingIntent.getActivity(
            context,
            requestCode,
            deepLinkIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val builtNotification = Notification.Builder(context, dmChannelId)
            .setTicker("$title: $body")
            .setWhen(System.currentTimeMillis())
            .setShowWhen(true)
            .setContentTitle(title)
            .setContentText(body)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .setCategory(Notification.CATEGORY_MESSAGE)
            .setNumber(unreadCount)
            .setGroup("lyndex_dm")
            .setOnlyAlertOnce(false)
            .setStyle(Notification.BigTextStyle().bigText(body))
            .build()

        nm.notify(accountId, conversationId.hashCode(), builtNotification)
    }

    private fun createNotificationChannel() {
        val name = context.getString(R.string.notifications)
        val descriptionText = context.getString(R.string.notification_channel_description)
        val importance = NotificationManager.IMPORTANCE_DEFAULT
        val channel =
            NotificationChannel(channelId, name, importance).apply {
                description = descriptionText
            }
        nm.createNotificationChannel(channel)
    }

    private fun createDirectMessageChannel() {
        val channel = NotificationChannel(
            dmChannelId,
            "Direct messages",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "New Lyndex direct messages"
            enableVibration(true)
        }
        nm.createNotificationChannel(channel)
    }
}
