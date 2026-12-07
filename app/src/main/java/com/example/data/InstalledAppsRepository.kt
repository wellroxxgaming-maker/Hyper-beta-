package com.example.data

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.Drawable
import android.net.Uri
import android.os.Build
import android.util.LruCache
import androidx.compose.ui.graphics.Color
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class DiscoveredAppsBundle(
    val tvApps: List<LauncherAppItem>,
    val mobileApps: List<LauncherAppItem>,
    val externalIntegrations: List<ExternalIntegrationStatus>
)

class InstalledAppsRepository(private val context: Context) {

    // Bounded in-memory LRU caches to protect 1-2 GB TV boxes
    private val iconCache = LruCache<String, Bitmap>(48)
    private val bannerCache = LruCache<String, Bitmap>(32)

    private val builtInTvTiles: List<LauncherAppItem> = listOf(
        LauncherAppItem(
            id = "builtin_smarttube_cinema",
            packageName = "builtin.smarttube_cinema",
            label = "SmartTube Cinema",
            subtitle = "AI Scenes • Slow-Mo • Bass",
            isTvApp = true,
            isBuiltInUtility = true,
            builtInAction = BuiltInTileAction.SMARTTUBE_CINEMA,
            accentColor = 0xFFEF4444,
            secondaryColor = 0xFF141414
        ),
        LauncherAppItem(
            id = "builtin_button_mapper",
            packageName = "builtin.button_mapper",
            label = "Button Remap",
            subtitle = "1x/2x/3x Key & Boot Map",
            isTvApp = true,
            isBuiltInUtility = true,
            builtInAction = BuiltInTileAction.BUTTON_MAPPER,
            accentColor = 0xFF16A34A,
            secondaryColor = 0xFF15803D
        ),
        LauncherAppItem(
            id = "builtin_file_browser",
            packageName = "builtin.file_browser",
            label = "HiFileManager",
            subtitle = "Internal & USB Explorer",
            isTvApp = true,
            isBuiltInUtility = true,
            builtInAction = BuiltInTileAction.FILE_BROWSER,
            accentColor = 0xFF0284C7,
            secondaryColor = 0xFF1E3A8A
        ),
        LauncherAppItem(
            id = "builtin_video_player",
            packageName = "builtin.video_player",
            label = "TV Video Player",
            subtitle = "Local & USB Playback",
            isTvApp = true,
            isBuiltInUtility = true,
            builtInAction = BuiltInTileAction.VIDEO_PLAYER,
            accentColor = 0xFFE11D48,
            secondaryColor = 0xFF9F1239
        ),
        LauncherAppItem(
            id = "builtin_tv_cleaner",
            packageName = "builtin.tv_cleaner",
            label = "TV Cleaner",
            subtitle = "Safe Cache & RAM Boost",
            isTvApp = true,
            isBuiltInUtility = true,
            builtInAction = BuiltInTileAction.TV_CLEANER,
            accentColor = 0xFF0EA5E9,
            secondaryColor = 0xFF0369A1
        ),
        LauncherAppItem(
            id = "builtin_app_hub",
            packageName = "builtin.app_hub",
            label = "Aptoide & SmartTube",
            subtitle = "TV Store & Video Hub",
            isTvApp = true,
            isBuiltInUtility = true,
            builtInAction = BuiltInTileAction.APP_HUB,
            accentColor = 0xFFEA580C,
            secondaryColor = 0xFF9A3412
        ),
        LauncherAppItem(
            id = "builtin_wallpapers",
            packageName = "builtin.wallpapers",
            label = "Wallpapers",
            subtitle = "CleanYourTV Themes",
            isTvApp = true,
            isBuiltInUtility = true,
            builtInAction = BuiltInTileAction.WALLPAPERS,
            accentColor = 0xFF7C3AED,
            secondaryColor = 0xFF4C1D95
        ),
        LauncherAppItem(
            id = "builtin_voice",
            packageName = "builtin.voice",
            label = "Voice (EN / ML)",
            subtitle = "Malayalam & English",
            isTvApp = true,
            isBuiltInUtility = true,
            builtInAction = BuiltInTileAction.VOICE_SEARCH,
            accentColor = 0xFF0D9488,
            secondaryColor = 0xFF115E59
        )
    )

    suspend fun discoverApps(): DiscoveredAppsBundle = withContext(Dispatchers.IO) {
        val pm = context.packageManager
        val selfPkg = context.packageName

        val tvPackages = linkedMapOf<String, LauncherAppItem>()
        val mobilePackages = linkedMapOf<String, LauncherAppItem>()

        // 1. Discover Android TV (Leanback) apps
        val leanbackIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LEANBACK_LAUNCHER)
        val leanbackResolved = queryActivitiesCompat(pm, leanbackIntent)
        for (info in leanbackResolved) {
            val pkg = info.activityInfo?.packageName ?: continue
            if (pkg == selfPkg || tvPackages.containsKey(pkg)) continue
            val label = info.loadLabel(pm)?.toString()?.takeIf { it.isNotBlank() } ?: pkg
            val accent = sampleAccentColor(pm, pkg)
            tvPackages[pkg] = LauncherAppItem(
                id = "tv_$pkg",
                packageName = pkg,
                label = label,
                subtitle = "Android TV App",
                isTvApp = true,
                accentColor = accent
            )
        }

        // 2. Discover Mobile / standard Launcher apps (strictly for Search, NEVER home bottom dock!)
        val mobileIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val mobileResolved = queryActivitiesCompat(pm, mobileIntent)
        for (info in mobileResolved) {
            val pkg = info.activityInfo?.packageName ?: continue
            if (pkg == selfPkg || tvPackages.containsKey(pkg) || mobilePackages.containsKey(pkg)) continue
            val label = info.loadLabel(pm)?.toString()?.takeIf { it.isNotBlank() } ?: pkg
            val accent = sampleAccentColor(pm, pkg)
            mobilePackages[pkg] = LauncherAppItem(
                id = "mob_$pkg",
                packageName = pkg,
                label = label,
                subtitle = "Mobile App",
                isTvApp = false,
                accentColor = accent
            )
        }

        // Real installed Android TV apps FIRST (just like CleanYourTV), followed by built-in utilities
        val installedTvSorted = tvPackages.values.sortedBy { it.label.lowercase() }
        val combinedTv = installedTvSorted + builtInTvTiles
        val sortedMobile = mobilePackages.values.sortedBy { it.label.lowercase() }

        DiscoveredAppsBundle(
            tvApps = combinedTv,
            mobileApps = sortedMobile,
            externalIntegrations = inspectExternalIntegrations(pm)
        )
    }

    /**
     * Loads the real Android TV 16:9 banner drawable if the app provides one (for CleanYourTV full-bleed tiles).
     */
    fun getAppBannerBitmap(packageName: String): Bitmap? {
        bannerCache.get(packageName)?.let { return it }
        return try {
            val pm = context.packageManager
            val banner: Drawable = pm.getApplicationBanner(packageName) ?: return null
            val width = banner.intrinsicWidth.coerceIn(160, 320)
            val height = banner.intrinsicHeight.coerceIn(90, 180)
            val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bitmap)
            banner.setBounds(0, 0, canvas.width, canvas.height)
            banner.draw(canvas)
            bannerCache.put(packageName, bitmap)
            bitmap
        } catch (_: Exception) {
            null
        }
    }

    fun getAppIconBitmap(packageName: String): Bitmap? {
        iconCache.get(packageName)?.let { return it }
        return try {
            val pm = context.packageManager
            val drawable: Drawable = pm.getApplicationIcon(packageName)
            val width = drawable.intrinsicWidth.coerceIn(48, 160)
            val height = drawable.intrinsicHeight.coerceIn(48, 160)
            val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bitmap)
            drawable.setBounds(0, 0, canvas.width, canvas.height)
            drawable.draw(canvas)
            iconCache.put(packageName, bitmap)
            bitmap
        } catch (_: Exception) {
            null
        }
    }

    fun launchApp(packageName: String): Result<Unit> {
        return try {
            val pm = context.packageManager
            val intent = pm.getLeanbackLaunchIntentForPackage(packageName)
                ?: pm.getLaunchIntentForPackage(packageName)
                ?: return Result.failure(IllegalStateException("App is not installed or has no launch activity."))
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun openExternalUrl(url: String): Result<Unit> {
        return try {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun inspectExternalIntegrations(pm: PackageManager): List<ExternalIntegrationStatus> {
        val aptoideCandidates = listOf("cm.aptoide.tv", "cm.aptoide.pt")
        val smartTubeCandidates = listOf(
            "com.liskovsoft.smarttubetv.beta",
            "com.liskovsoft.smarttubetv",
            "com.teamsmart.videomanager.tv",
            "org.smarttube.beta"
        )

        val installedAptoide = aptoideCandidates.firstOrNull { isPackageInstalled(pm, it) }
        val installedSmartTube = smartTubeCandidates.firstOrNull { isPackageInstalled(pm, it) }

        return listOf(
            ExternalIntegrationStatus(
                id = "aptoide",
                name = "Aptoide TV",
                tagline = "Independent TV app store for Android TV & set-top boxes",
                installedPackage = installedAptoide,
                fallbackUrl = "https://tv.aptoide.com",
                accentColor = Color(0xFFFF6D00)
            ),
            ExternalIntegrationStatus(
                id = "smarttube",
                name = "SmartTube",
                tagline = "Open-source ad-free TV video client built for Android TV remotes",
                installedPackage = installedSmartTube,
                fallbackUrl = "https://smarttubeapp.github.io",
                accentColor = Color(0xFFE11D48)
            )
        )
    }

    private fun isPackageInstalled(pm: PackageManager, pkg: String): Boolean {
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.getPackageInfo(pkg, PackageManager.PackageInfoFlags.of(0))
            } else {
                @Suppress("DEPRECATION")
                pm.getPackageInfo(pkg, 0)
            }
            true
        } catch (_: Exception) {
            false
        }
    }

    private fun queryActivitiesCompat(pm: PackageManager, intent: Intent) =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.queryIntentActivities(intent, PackageManager.ResolveInfoFlags.of(0))
        } else {
            @Suppress("DEPRECATION")
            pm.queryIntentActivities(intent, 0)
        }

    // Ultra-lightweight 12x12 color sampler for dynamic focus background shifting (zero Palette lib overhead)
    private fun sampleAccentColor(pm: PackageManager, pkg: String): Long {
        val fallbackPalette = longArrayOf(
            0xFF2563EB, 0xFF0EA5E9, 0xFF16A34A, 0xFFE11D48,
            0xFFD97706, 0xFF7C3AED, 0xFF0D9488, 0xFF4F46E5
        )
        return try {
            val drawable = pm.getApplicationIcon(pkg)
            val bmp = Bitmap.createBitmap(12, 12, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bmp)
            drawable.setBounds(0, 0, 12, 12)
            drawable.draw(canvas)
            var rSum = 0L
            var gSum = 0L
            var bSum = 0L
            var count = 0L
            for (x in 2 until 10) {
                for (y in 2 until 10) {
                    val pixel = bmp.getPixel(x, y)
                    val a = (pixel ushr 24) and 0xFF
                    if (a > 128) {
                        val r = (pixel ushr 16) and 0xFF
                        val g = (pixel ushr 8) and 0xFF
                        val b = pixel and 0xFF
                        if (r + g + b > 60 && r + g + b < 710) {
                            rSum += r
                            gSum += g
                            bSum += b
                            count++
                        }
                    }
                }
            }
            bmp.recycle()
            if (count > 0) {
                val r = (rSum / count).toInt().coerceIn(30, 235)
                val g = (gSum / count).toInt().coerceIn(30, 235)
                val b = (bSum / count).toInt().coerceIn(40, 245)
                (0xFFL shl 24) or (r.toLong() shl 16) or (g.toLong() shl 8) or b.toLong()
            } else {
                fallbackPalette[kotlin.math.abs(pkg.hashCode()) % fallbackPalette.size]
            }
        } catch (_: Exception) {
            fallbackPalette[kotlin.math.abs(pkg.hashCode()) % fallbackPalette.size]
        }
    }
}
