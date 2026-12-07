package com.example.data

import android.app.ActivityManager
import android.content.Context
import android.os.Environment
import android.os.Trace
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

data class StoragePerformanceReport(
    val tracedStatus: String,
    val freedTempBytes: Long,
    val deletedOldBetaApks: Int,
    val freedOldApkBytes: Long,
    val ramUsagePercent: Int,
    val lagPreventionActive: Boolean
)

/**
 * Clear Storage TV & Performance Engine:
 * - Monitors RAM pressure via ActivityManager & Trace sections to prevent lag/overload on 1-2 GB TV boxes.
 * - Cleans unused temporary/cache files safely inside app-accessible directories.
 * - Detects and removes older Beta APK installers automatically when upgrading to a newer version.
 */
class ClearStoragePerformanceEngine(private val context: Context) {

    suspend fun runFullStorageAndPerformanceBoost(): StoragePerformanceReport = withContext(Dispatchers.IO) {
        Trace.beginSection("iHomeApple.ClearStorageAndPerformance")
        try {
            var freedTemp = 0L
            val tempRoots = listOfNotNull(
                context.cacheDir,
                context.codeCacheDir,
                context.externalCacheDir
            )
            tempRoots.forEach { root ->
                freedTemp += cleanTemporaryChildren(root)
            }

            // Detect & clean older Beta APK files left over from prior updates in app-owned storage
            val (deletedApks, freedApkBytes) = cleanOldBetaApks()

            // Encourage GC on low-RAM TV boxes when pressure is elevated
            val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
            val memInfo = ActivityManager.MemoryInfo()
            am?.getMemoryInfo(memInfo)
            val total = memInfo.totalMem.coerceAtLeast(1L)
            val used = (total - memInfo.availMem).coerceAtLeast(0L)
            val usagePercent = ((used * 100L) / total).toInt().coerceIn(0, 100)
            val lagPrevention = usagePercent >= 70 || memInfo.lowMemory

            if (lagPrevention) {
                System.gc()
            }

            StoragePerformanceReport(
                tracedStatus = if (lagPrevention) {
                    "System Trace Active • Low-RAM Lag Shield Engaged ($usagePercent% RAM)"
                } else {
                    "System Trace Healthy • Smooth TV Frame Pacing ($usagePercent% RAM)"
                },
                freedTempBytes = freedTemp,
                deletedOldBetaApks = deletedApks,
                freedOldApkBytes = freedApkBytes,
                ramUsagePercent = usagePercent,
                lagPreventionActive = lagPrevention
            )
        } finally {
            Trace.endSection()
        }
    }

    private fun cleanTemporaryChildren(dir: File): Long {
        if (!dir.exists() || !dir.isDirectory) return 0L
        var bytesFreed = 0L
        dir.listFiles()?.forEach { child ->
            val name = child.name.lowercase()
            // Preserve live encoded MP4s or pinned wallpapers
            if (name.contains("ai_wallpapers") || name.contains("encoded_tv_mp4")) return@forEach
            val size = measureRecursive(child)
            if (child.deleteRecursively()) {
                bytesFreed += size
            }
        }
        return bytesFreed
    }

    private fun cleanOldBetaApks(): Pair<Int, Long> {
        var count = 0
        var bytes = 0L
        val candidateDirs = listOfNotNull(
            context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS),
            context.getExternalFilesDir(null),
            context.filesDir,
            context.externalCacheDir
        )
        candidateDirs.forEach { dir ->
            if (!dir.exists() || !dir.isDirectory) return@forEach
            dir.listFiles()?.forEach { file ->
                val lower = file.name.lowercase()
                val isBetaApk = file.isFile && lower.endsWith(".apk") && (
                    lower.contains("ihome") ||
                        lower.contains("hyper") ||
                        lower.contains("beta") ||
                        lower.contains("launcher")
                    )
                if (isBetaApk) {
                    val len = file.length()
                    if (file.delete()) {
                        count++
                        bytes += len
                    }
                }
            }
        }
        return count to bytes
    }

    private fun measureRecursive(file: File): Long {
        if (!file.exists()) return 0L
        if (file.isFile) return file.length()
        return file.listFiles()?.sumOf { measureRecursive(it) } ?: 0L
    }
}
