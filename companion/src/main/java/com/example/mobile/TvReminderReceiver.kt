package com.example.mobile

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class TvReminderReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        val reminderId = intent.getIntExtra(CompanionNotificationHelper.EXTRA_REMINDER_ID, 1001)
        val title = intent.getStringExtra(CompanionNotificationHelper.EXTRA_REMINDER_TITLE)
            ?: "Scheduled TV Auto-Off"
        val timeLabel = intent.getStringExtra(CompanionNotificationHelper.EXTRA_REMINDER_TIME) ?: "Now"
        val repeatDaily = intent.getBooleanExtra(CompanionNotificationHelper.EXTRA_REPEAT_DAILY, false)
        val autoSendOff = intent.getBooleanExtra(CompanionNotificationHelper.EXTRA_AUTO_SEND_OFF, true)
        val hour = intent.getIntExtra(CompanionNotificationHelper.EXTRA_HOUR, 22)
        val minute = intent.getIntExtra(CompanionNotificationHelper.EXTRA_MINUTE, 30)

        when (action) {
            ACTION_SNOOZE_REMINDER -> {
                ReminderScheduler.scheduleSnooze10Min(context, reminderId, title)
                CompanionNotificationHelper.dismissReminderNotification(context, reminderId)
                return
            }

            ACTION_SEND_TV_OFF_NOW -> {
                val pending = goAsync()
                CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
                    try {
                        val note = dispatchPowerOffToSavedTv(context)
                        CompanionNotificationHelper.showTvOffReminderNotification(
                            context = context,
                            reminderId = reminderId,
                            title = title,
                            timeLabel = "TV Off Sent",
                            deliveryNote = note
                        )
                    } finally {
                        pending.finish()
                    }
                }
                return
            }

            ACTION_TV_OFF_REMINDER -> {
                val pending = goAsync()
                CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
                    try {
                        val deliveryNote = if (autoSendOff) {
                            dispatchPowerOffToSavedTv(context)
                        } else {
                            "Time to switch off your Android TV."
                        }
                        CompanionNotificationHelper.showTvOffReminderNotification(
                            context = context,
                            reminderId = reminderId,
                            title = title,
                            timeLabel = timeLabel,
                            deliveryNote = deliveryNote
                        )

                        if (repeatDaily) {
                            ReminderScheduler.scheduleReminder(
                                context = context,
                                reminder = TvOffReminder(
                                    id = reminderId,
                                    title = title,
                                    hour = hour,
                                    minute = minute,
                                    repeatDaily = true,
                                    enabled = true,
                                    autoSendTvOff = autoSendOff
                                )
                            )
                        }
                    } finally {
                        pending.finish()
                    }
                }
            }
        }
    }

    private suspend fun dispatchPowerOffToSavedTv(context: Context): String {
        val prefs = CompanionPreferencesRepository(context).getSnapshot()
        val conn = TvConnectionManager(context)
        return try {
            val payload = mapOf("code" to RemoteCommand.POWER_OFF.wireCode, "adbKey" to RemoteCommand.POWER_OFF.adbKeyCode.toString())
            when {
                prefs.preferredTransport == ConnectionTransport.BLUETOOTH && prefs.bluetoothMac.isNotBlank() -> {
                    conn.sendBluetoothCommand(prefs.bluetoothMac, "POWER_OFF", payload)
                        .fold(
                            onSuccess = { "TV Power-Off signal sent via Bluetooth (${prefs.bluetoothName})." },
                            onFailure = { "Time to switch off TV (Bluetooth offline — tap Turn Off TV Now when near TV)." }
                        )
                }
                prefs.wifiHost.isNotBlank() -> {
                    conn.sendWifiCommand(prefs.wifiHost, prefs.wifiPort, "POWER_OFF", payload)
                        .fold(
                            onSuccess = { "TV Sleep/Off signal sent via Wi-Fi (${prefs.wifiHost})." },
                            onFailure = { "Time to switch off TV (Wi-Fi TV unreachable — tap Turn Off TV Now)." }
                        )
                }
                prefs.wirelessDebugHost.isNotBlank() -> {
                    conn.sendWifiCommand(prefs.wirelessDebugHost, prefs.wirelessDebugPort, "POWER_OFF", payload)
                        .fold(
                            onSuccess = { "TV Sleep/Off dispatched to Wireless Debug (${prefs.wirelessDebugHost})." },
                            onFailure = { "Time to turn off your Android TV!" }
                        )
                }
                else -> "Time to switch off your Android TV! Connect TV in iHome Remote for automatic shutdown."
            }
        } finally {
            conn.release()
        }
    }

    companion object {
        const val ACTION_TV_OFF_REMINDER = "com.example.mobile.ACTION_TV_OFF_REMINDER"
        const val ACTION_SEND_TV_OFF_NOW = "com.example.mobile.ACTION_SEND_TV_OFF_NOW"
        const val ACTION_SNOOZE_REMINDER = "com.example.mobile.ACTION_SNOOZE_REMINDER"
    }
}
