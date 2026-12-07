package com.example.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.MainActivity
import com.example.data.PreferencesRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * Inbuilt TV Boot Receiver:
 * 1. Immediately starts the mandatory Trucker of Well ROXX background ChannelNotificationService.
 * 2. Respects the user's Launch-on-Boot app preference (or brings up iHome Apple cleanly).
 */
class TvBootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        if (action != Intent.ACTION_BOOT_COMPLETED && action != Intent.ACTION_LOCKED_BOOT_COMPLETED) {
            return
        }

        // Always keep mandatory channel notification monitor active after reboot
        ChannelNotificationService.startMandatory(context, checkImmediately = true)

        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val repo = PreferencesRepository(context.applicationContext)
                val settings = repo.settingsFlow.first()
                val bootPkg = settings.launchOnBootPackage
                if (bootPkg.isNotBlank()) {
                    val pm = context.packageManager
                    val launchIntent = pm.getLeanbackLaunchIntentForPackage(bootPkg)
                        ?: pm.getLaunchIntentForPackage(bootPkg)
                    if (launchIntent != null) {
                        launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        context.startActivity(launchIntent)
                    }
                } else {
                    val homeIntent = Intent(context, MainActivity::class.java).apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                    }
                    runCatching { context.startActivity(homeIntent) }
                }
            } catch (_: Exception) {
                // Safe no-op on restricted Android TV firmware
            } finally {
                pendingResult.finish()
            }
        }
    }
}
