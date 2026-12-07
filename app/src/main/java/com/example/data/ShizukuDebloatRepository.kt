package com.example.data

import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.net.Uri
import android.provider.Settings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

enum class DebloatSafetyTier(val label: String) {
    RECOMMENDED("Safe Bloatware"),
    CAUTION("Review First"),
    SYSTEM_CORE("Protected System")
}

data class DebloatAppCandidate(
    val packageName: String,
    val label: String,
    val isSystemApp: Boolean,
    val safetyTier: DebloatSafetyTier,
    val shortNote: String
)

data class ShizukuEnvironmentStatus(
    val isShizukuInstalled: Boolean,
    val statusHeadline: String,
    val guidanceSteps: List<String>
)

/**
 * Shizuku + Grant + Canta-style Bloatware Remover Helper for Android TV.
 * Detects Shizuku, lists bloatware candidates, opens Shizuku/Wireless Debugging/Uninstall flows,
 * and pairs with Firebase AI Logic (AiStudioRepository) for per-package AI safety guides.
 */
class ShizukuDebloatRepository(private val context: Context) {

    companion object {
        const val SHIZUKU_PACKAGE = "moe.shizuku.privileged.api"
        private val KNOWN_BLOAT_KEYWORDS = listOf(
            "partner", "preinstall", "demo", "promo", "sponsored", "analytics",
            "feedback", "bugreport", "netflix.partner", "primevideo.livingroom.stub",
            "facebook", "tiktok", "weather.stub", "shopping", "adservice", "gamecenter"
        )
        private val PROTECTED_KEYWORDS = listOf(
            "com.android.systemui", "com.android.settings", "android.tv.settings",
            "com.google.android.gms", "com.android.vending", "com.android.providers",
            "com.android.inputmethod", "com.google.android.inputmethod", "com.android.bluetooth"
        )
    }

    fun inspectShizukuStatus(): ShizukuEnvironmentStatus {
        val installed = runCatching {
            context.packageManager.getPackageInfo(SHIZUKU_PACKAGE, 0)
            true
        }.getOrDefault(false)

        return if (installed) {
            ShizukuEnvironmentStatus(
                isShizukuInstalled = true,
                statusHeadline = "Shizuku Installed • Ready for Grant & Debloat",
                guidanceSteps = listOf(
                    "1. Open Shizuku and start via Wireless Debugging (ADB).",
                    "2. Authorize iHome Apple / Canta inside Shizuku -> Authorized Apps.",
                    "3. Select any app below, tap \"AI Safety Guide\" first, then Uninstall / Disable."
                )
            )
        } else {
            ShizukuEnvironmentStatus(
                isShizukuInstalled = false,
                statusHeadline = "Shizuku Not Installed (Standard TV Uninstall Active)",
                guidanceSteps = listOf(
                    "1. Install Shizuku via Aptoide TV / Play Store for system-level debloating.",
                    "2. Enable Developer Options -> Wireless Debugging to grant Shizuku permission.",
                    "3. You can still inspect packages with AI Safety Guide and uninstall user apps now."
                )
            )
        }
    }

    suspend fun scanInstalledCandidates(): List<DebloatAppCandidate> = withContext(Dispatchers.IO) {
        val pm = context.packageManager
        val selfPkg = context.packageName
        val apps = runCatching { pm.getInstalledApplications(0) }.getOrDefault(emptyList())

        apps.asSequence()
            .filter { it.packageName != selfPkg }
            .mapNotNull { info ->
                val pkg = info.packageName
                val isSystem = (info.flags and ApplicationInfo.FLAG_SYSTEM) != 0
                val label = runCatching { pm.getApplicationLabel(info).toString() }.getOrDefault(pkg)
                val tier = classifyPackage(pkg, isSystem)
                val note = when (tier) {
                    DebloatSafetyTier.RECOMMENDED -> "Safe candidate to disable or remove on TV boxes."
                    DebloatSafetyTier.CAUTION -> if (isSystem) "Vendor/OEM TV package — run AI Safety Guide first." else "User-installed app — removable anytime."
                    DebloatSafetyTier.SYSTEM_CORE -> "Critical Android TV core component — keep enabled."
                }
                DebloatAppCandidate(
                    packageName = pkg,
                    label = label,
                    isSystemApp = isSystem,
                    safetyTier = tier,
                    shortNote = note
                )
            }
            .sortedWith(
                compareBy<DebloatAppCandidate> { it.safetyTier.ordinal }
                    .thenBy { it.label.lowercase() }
            )
            .take(60)
            .toList()
    }

    private fun classifyPackage(pkg: String, isSystem: Boolean): DebloatSafetyTier {
        val lower = pkg.lowercase()
        if (PROTECTED_KEYWORDS.any { lower.startsWith(it) || lower.contains(it) }) {
            return DebloatSafetyTier.SYSTEM_CORE
        }
        if (KNOWN_BLOAT_KEYWORDS.any { lower.contains(it) }) {
            return DebloatSafetyTier.RECOMMENDED
        }
        return if (!isSystem) DebloatSafetyTier.RECOMMENDED else DebloatSafetyTier.CAUTION
    }

    fun openShizukuOrDownload(): Result<Unit> = runCatching {
        val pm = context.packageManager
        val launch = pm.getLeanbackLaunchIntentForPackage(SHIZUKU_PACKAGE)
            ?: pm.getLaunchIntentForPackage(SHIZUKU_PACKAGE)
        if (launch != null) {
            launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(launch)
        } else {
            val web = Intent(Intent.ACTION_VIEW, Uri.parse("https://shizuku.rikka.app/")).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(web)
        }
    }

    fun openWirelessDebuggingSettings(): Result<Unit> = runCatching {
        val devIntent = Intent(Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(devIntent) }.getOrElse {
            val fallback = Intent(Settings.ACTION_SETTINGS).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(fallback)
        }
    }

    fun requestUninstallOrDisable(packageName: String, isSystemApp: Boolean): Result<Unit> = runCatching {
        if (!isSystemApp) {
            val deleteIntent = Intent(Intent.ACTION_DELETE, Uri.parse("package:$packageName")).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(deleteIntent)
        } else {
            val appInfo = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:$packageName")).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(appInfo)
        }
    }
}
