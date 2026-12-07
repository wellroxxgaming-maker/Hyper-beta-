package com.example.mobile

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import java.util.Calendar

object ReminderScheduler {

    fun computeNextTriggerMillis(
        hour: Int,
        minute: Int,
        nowMillis: Long = System.currentTimeMillis()
    ): Long {
        val cal = Calendar.getInstance().apply {
            timeInMillis = nowMillis
            set(Calendar.HOUR_OF_DAY, hour.coerceIn(0, 23))
            set(Calendar.MINUTE, minute.coerceIn(0, 59))
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        if (cal.timeInMillis <= nowMillis + 1_000L) {
            cal.add(Calendar.DAY_OF_YEAR, 1)
        }
        return cal.timeInMillis
    }

    fun scheduleReminder(context: Context, reminder: TvOffReminder) {
        cancelReminder(context, reminder.id)
        if (!reminder.enabled) return

        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val triggerAt = computeNextTriggerMillis(reminder.hour, reminder.minute)
        val pending = buildReminderPendingIntent(context, reminder)

        scheduleSafely(alarmManager, triggerAt, pending)
    }

    fun scheduleSnooze10Min(context: Context, reminderId: Int, title: String) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val triggerAt = System.currentTimeMillis() + 10L * 60L * 1000L
        val cal = Calendar.getInstance().apply { timeInMillis = triggerAt }
        val snoozed = TvOffReminder(
            id = reminderId,
            title = "$title (Snoozed)",
            hour = cal.get(Calendar.HOUR_OF_DAY),
            minute = cal.get(Calendar.MINUTE),
            repeatDaily = false,
            enabled = true,
            autoSendTvOff = true
        )
        scheduleSafely(alarmManager, triggerAt, buildReminderPendingIntent(context, snoozed))
    }

    fun cancelReminder(context: Context, reminderId: Int) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val intent = Intent(context, TvReminderReceiver::class.java).apply {
            action = TvReminderReceiver.ACTION_TV_OFF_REMINDER
        }
        val pending = PendingIntent.getBroadcast(
            context,
            reminderId,
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (pending != null) {
            alarmManager.cancel(pending)
            pending.cancel()
        }
    }

    private fun buildReminderPendingIntent(context: Context, reminder: TvOffReminder): PendingIntent {
        val intent = Intent(context, TvReminderReceiver::class.java).apply {
            action = TvReminderReceiver.ACTION_TV_OFF_REMINDER
            putExtra(CompanionNotificationHelper.EXTRA_REMINDER_ID, reminder.id)
            putExtra(CompanionNotificationHelper.EXTRA_REMINDER_TITLE, reminder.title)
            putExtra(CompanionNotificationHelper.EXTRA_REMINDER_TIME, reminder.formattedTime12h())
            putExtra(CompanionNotificationHelper.EXTRA_REPEAT_DAILY, reminder.repeatDaily)
            putExtra(CompanionNotificationHelper.EXTRA_AUTO_SEND_OFF, reminder.autoSendTvOff)
            putExtra(CompanionNotificationHelper.EXTRA_HOUR, reminder.hour)
            putExtra(CompanionNotificationHelper.EXTRA_MINUTE, reminder.minute)
        }
        return PendingIntent.getBroadcast(
            context,
            reminder.id,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun scheduleSafely(
        alarmManager: AlarmManager,
        triggerAtMillis: Long,
        pendingIntent: PendingIntent
    ) {
        val canExact = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            alarmManager.canScheduleExactAlarms()
        } else {
            true
        }
        runCatching {
            if (canExact) {
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
            } else {
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
            }
        }.onFailure {
            runCatching {
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
            }
        }
    }
}
