package com.example.mobile

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat

object CompanionNotificationHelper {
    const val CHANNEL_REMINDERS = "ihome_tv_off_reminders"
    const val CHANNEL_UPDATES = "ihome_wireless_tv_updates"

    const val EXTRA_OPEN_TAB = "extra_open_tab"
    const val EXTRA_REMINDER_ID = "extra_reminder_id"
    const val EXTRA_REMINDER_TITLE = "extra_reminder_title"
    const val EXTRA_REMINDER_TIME = "extra_reminder_time"
    const val EXTRA_REPEAT_DAILY = "extra_repeat_daily"
    const val EXTRA_AUTO_SEND_OFF = "extra_auto_send_off"
    const val EXTRA_HOUR = "extra_hour"
    const val EXTRA_MINUTE = "extra_minute"

    fun ensureChannels(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

            val reminderChannel = NotificationChannel(
                CHANNEL_REMINDERS,
                context.getString(R.string.reminder_channel_name),
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = context.getString(R.string.reminder_channel_desc)
                enableVibration(true)
            }

            val updateChannel = NotificationChannel(
                CHANNEL_UPDATES,
                context.getString(R.string.update_channel_name),
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = context.getString(R.string.update_channel_desc)
                enableVibration(true)
            }

            manager.createNotificationChannel(reminderChannel)
            manager.createNotificationChannel(updateChannel)
        }
    }

    fun canPostNotifications(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun showTvOffReminderNotification(
        context: Context,
        reminderId: Int,
        title: String,
        timeLabel: String,
        deliveryNote: String
    ) {
        ensureChannels(context)
        if (!canPostNotifications(context)) return

        val openAppIntent = Intent(context, MobileMainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_OPEN_TAB, CompanionTab.REMINDERS.name)
        }
        val contentPending = PendingIntent.getActivity(
            context,
            reminderId,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val turnOffNowIntent = Intent(context, TvReminderReceiver::class.java).apply {
            action = TvReminderReceiver.ACTION_SEND_TV_OFF_NOW
            putExtra(EXTRA_REMINDER_ID, reminderId)
            putExtra(EXTRA_REMINDER_TITLE, title)
        }
        val turnOffPending = PendingIntent.getBroadcast(
            context,
            reminderId + 20_000,
            turnOffNowIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val snoozeIntent = Intent(context, TvReminderReceiver::class.java).apply {
            action = TvReminderReceiver.ACTION_SNOOZE_REMINDER
            putExtra(EXTRA_REMINDER_ID, reminderId)
            putExtra(EXTRA_REMINDER_TITLE, title)
        }
        val snoozePending = PendingIntent.getBroadcast(
            context,
            reminderId + 30_000,
            snoozeIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_REMINDERS)
            .setSmallIcon(R.drawable.ic_companion_launcher)
            .setContentTitle("TV Off Reminder • $timeLabel")
            .setContentText("$title — $deliveryNote")
            .setStyle(
                NotificationCompat.BigTextStyle()
                    .bigText("$title ($timeLabel)\n$deliveryNote")
            )
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setAutoCancel(true)
            .setContentIntent(contentPending)
            .addAction(android.R.drawable.ic_lock_power_off, "Turn Off TV Now", turnOffPending)
            .addAction(android.R.drawable.ic_menu_recent_history, "Snooze 10m", snoozePending)
            .build()

        runCatching {
            NotificationManagerCompat.from(context).notify(40_000 + reminderId, notification)
        }
    }

    fun showWirelessUpdateNotification(
        context: Context,
        versionTag: String,
        title: String,
        notes: String
    ) {
        ensureChannels(context)
        if (!canPostNotifications(context)) return

        val openUpdatesIntent = Intent(context, MobileMainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_OPEN_TAB, CompanionTab.UPDATES.name)
        }
        val pending = PendingIntent.getActivity(
            context,
            51_001,
            openUpdatesIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_UPDATES)
            .setSmallIcon(R.drawable.ic_companion_launcher)
            .setContentTitle("New TV Update Ready: $versionTag")
            .setContentText("$title — Tap to update TV via Wireless Debugging")
            .setStyle(
                NotificationCompat.BigTextStyle()
                    .bigText("$title ($versionTag)\n$notes\n\nOpen iHome Remote to send via Wireless Debugging.")
            )
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(pending)
            .build()

        runCatching {
            NotificationManagerCompat.from(context).notify(51_001, notification)
        }
    }

    fun dismissReminderNotification(context: Context, reminderId: Int) {
        runCatching {
            NotificationManagerCompat.from(context).cancel(40_000 + reminderId)
        }
    }
}
