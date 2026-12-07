package com.example.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.net.Uri
import android.os.Build
import android.os.IBinder
import android.util.Log
import androidx.core.app.NotificationCompat
import com.example.R
import com.example.data.ChannelVideoAlert
import com.example.data.CreatorLinks
import com.example.data.PreferencesRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL

private const val TAG = "ChannelNotifyService"
private const val CHANNEL_MONITOR_ID = "ihome_creator_monitor_bg"
private const val CHANNEL_UPLOAD_ALERTS_ID = "ihome_creator_upload_alerts"
private const val MONITOR_NOTIF_ID = 42301
private const val UPLOAD_ALERT_NOTIF_ID = 42302
private const val POLL_INTERVAL_MS = 12 * 60 * 1000L // Check every 12 minutes

object ChannelNotificationBus {
    private val _latestAlert = MutableStateFlow<ChannelVideoAlert?>(null)
    val latestAlert: StateFlow<ChannelVideoAlert?> = _latestAlert.asStateFlow()

    private val _lastCheckedLabel = MutableStateFlow("Active • Monitoring ${CreatorLinks.CREATOR_CHANNEL_HANDLE}")
    val lastCheckedLabel: StateFlow<String> = _lastCheckedLabel.asStateFlow()

    fun emitAlert(alert: ChannelVideoAlert) {
        _latestAlert.value = alert
    }

    fun dismissBanner() {
        _latestAlert.value = null
    }

    fun updateStatus(label: String) {
        _lastCheckedLabel.value = label
    }
}

/**
 * Mandatory always-on background service that monitors Trucker of Well ROXX
 * (https://youtube.com/@truckerofwellroxx?si=2JW49bvSAz_I_cQI) for any new
 * YouTube Videos or Shorts and posts an instant Android TV notification + in-launcher alert.
 * This service is intentionally permanent and has no disable toggle in Settings.
 */
class ChannelNotificationService : Service() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private lateinit var preferencesRepository: PreferencesRepository

    override fun onCreate() {
        super.onCreate()
        preferencesRepository = PreferencesRepository(applicationContext)
        ensureNotificationChannels()
        startForegroundSafely()
        startPollingLoop()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_CHECK_NOW) {
            scope.launch { checkChannelOnce() }
        }
        return START_STICKY
    }

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun ensureNotificationChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = getSystemService(NotificationManager::class.java) ?: return
            val bgChannel = NotificationChannel(
                CHANNEL_MONITOR_ID,
                "Creator Channel Live Monitor",
                NotificationManager.IMPORTANCE_MIN
            ).apply {
                description = "Always-on background check for new Videos & Shorts on ${CreatorLinks.CREATOR_CHANNEL_LABEL}"
                setShowBadge(false)
            }
            val alertChannel = NotificationChannel(
                CHANNEL_UPLOAD_ALERTS_ID,
                "New Videos & Shorts (${CreatorLinks.CREATOR_CHANNEL_LABEL})",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Instant alerts whenever ${CreatorLinks.CREATOR_CHANNEL_HANDLE} uploads a Video or Short"
            }
            nm.createNotificationChannel(bgChannel)
            nm.createNotificationChannel(alertChannel)
        }
    }

    private fun startForegroundSafely() {
        val notification: Notification = NotificationCompat.Builder(this, CHANNEL_MONITOR_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("${CreatorLinks.CREATOR_CHANNEL_LABEL} Live Monitor")
            .setContentText("Always-on Videos & Shorts alerts active")
            .setOngoing(true)
            .setSilent(true)
            .setPriority(NotificationCompat.PRIORITY_MIN)
            .build()

        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                startForeground(
                    MONITOR_NOTIF_ID,
                    notification,
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
                )
            } else {
                startForeground(MONITOR_NOTIF_ID, notification)
            }
        }.onFailure { e ->
            Log.w(TAG, "Foreground start restricted on this TV box; running background monitor", e)
        }
    }

    private fun startPollingLoop() {
        scope.launch {
            while (isActive) {
                runCatching { checkChannelOnce() }
                    .onFailure { Log.w(TAG, "Channel check deferred (offline or restricted)", it) }
                delay(POLL_INTERVAL_MS)
            }
        }
    }

    private suspend fun checkChannelOnce() = withContext(Dispatchers.IO) {
        val saved = preferencesRepository.settingsFlow.first()
        var channelId = saved.resolvedChannelId
        if (channelId.isBlank()) {
            channelId = resolveChannelIdFromHandleUrl(CreatorLinks.CREATOR_CHANNEL_URL).orEmpty()
            if (channelId.isNotBlank()) {
                preferencesRepository.saveChannelNotificationState(channelId, saved.lastNotifiedVideoId)
            }
        }

        if (channelId.isBlank()) {
            ChannelNotificationBus.updateStatus("Active • Waiting for network (${CreatorLinks.CREATOR_CHANNEL_HANDLE})")
            return@withContext
        }

        val feedUrl = "https://www.youtube.com/feeds/videos.xml?channel_id=$channelId"
        val xml = fetchUrlText(feedUrl) ?: return@withContext
        val latest = parseLatestAtomEntry(xml) ?: return@withContext

        ChannelNotificationBus.updateStatus("Live • Latest: ${latest.title.take(36)}")

        val previousId = saved.lastNotifiedVideoId
        if (latest.videoId != previousId) {
            preferencesRepository.saveChannelNotificationState(channelId, latest.videoId)
            // Notify whenever a new upload arrives (and on first discovery so user sees live channel activity)
            ChannelNotificationBus.emitAlert(latest)
            postUploadNotification(latest)
        }
    }

    private fun resolveChannelIdFromHandleUrl(urlStr: String): String? {
        val html = fetchUrlText(urlStr) ?: return null
        val patterns = listOf(
            Regex("\"channelId\":\"(UC[a-zA-Z0-9_-]{20,})\""),
            Regex("\"externalId\":\"(UC[a-zA-Z0-9_-]{20,})\""),
            Regex("https://www\\.youtube\\.com/channel/(UC[a-zA-Z0-9_-]{20,})")
        )
        for (regex in patterns) {
            val match = regex.find(html)
            if (match != null) return match.groupValues[1]
        }
        return null
    }

    private fun parseLatestAtomEntry(xml: String): ChannelVideoAlert? {
        val entryMatch = Regex("<entry>([\\s\\S]*?)</entry>").find(xml) ?: return null
        val entry = entryMatch.groupValues[1]
        val videoId = Regex("<yt:videoId>([^<]+)</yt:videoId>").find(entry)?.groupValues?.get(1)?.trim()
            ?: return null
        val rawTitle = Regex("<title>([^<]+)</title>").find(entry)?.groupValues?.get(1)?.trim()
            ?: "New Video from ${CreatorLinks.CREATOR_CHANNEL_LABEL}"
        val link = Regex("<link[^>]+href=\"([^\"]+)\"").find(entry)?.groupValues?.get(1)
            ?: "https://www.youtube.com/watch?v=$videoId"
        val published = Regex("<published>([^<]+)</published>").find(entry)?.groupValues?.get(1)?.take(10)
            ?: "Just now"
        val decodedTitle = decodeXmlEntities(rawTitle)
        val isShort = link.contains("/shorts/", ignoreCase = true) ||
            decodedTitle.contains("#short", ignoreCase = true)

        return ChannelVideoAlert(
            videoId = videoId,
            title = decodedTitle,
            url = link,
            isShort = isShort,
            publishedLabel = published
        )
    }

    private fun decodeXmlEntities(input: String): String = input
        .replace("&amp;", "&")
        .replace("&quot;", "\"")
        .replace("&#39;", "'")
        .replace("&lt;", "<")
        .replace("&gt;", ">")

    private fun fetchUrlText(urlStr: String): String? {
        var conn: HttpURLConnection? = null
        return try {
            conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
                connectTimeout = 9_000
                readTimeout = 10_000
                instanceFollowRedirects = true
                setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android 14; TV) AppleWebKit/537.36")
            }
            if (conn.responseCode in 200..299) {
                BufferedReader(InputStreamReader(conn.inputStream)).use { reader ->
                    val sb = StringBuilder()
                    var line: String?
                    var chars = 0
                    while (reader.readLine().also { line = it } != null && chars < 260_000) {
                        sb.append(line).append('\n')
                        chars += line!!.length
                    }
                    sb.toString()
                }
            } else {
                null
            }
        } catch (_: Exception) {
            null
        } finally {
            conn?.disconnect()
        }
    }

    private fun postUploadNotification(alert: ChannelVideoAlert) {
        runCatching {
            val watchIntent = Intent(Intent.ACTION_VIEW, Uri.parse(alert.url)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            val flags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            val pendingIntent = PendingIntent.getActivity(this, UPLOAD_ALERT_NOTIF_ID, watchIntent, flags)

            val kind = if (alert.isShort) "New Short" else "New Video"
            val notif = NotificationCompat.Builder(this, CHANNEL_UPLOAD_ALERTS_ID)
                .setSmallIcon(R.mipmap.ic_launcher)
                .setContentTitle("$kind • ${CreatorLinks.CREATOR_CHANNEL_LABEL}")
                .setContentText(alert.title)
                .setStyle(NotificationCompat.BigTextStyle().bigText(alert.title))
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setAutoCancel(true)
                .setContentIntent(pendingIntent)
                .build()

            val nm = getSystemService(NotificationManager::class.java)
            nm?.notify(UPLOAD_ALERT_NOTIF_ID, notif)
        }
    }

    companion object {
        private const val ACTION_CHECK_NOW = "com.example.action.CHECK_CHANNEL_NOW"

        fun startMandatory(context: Context, checkImmediately: Boolean = true) {
            val appCtx = context.applicationContext
            val intent = Intent(appCtx, ChannelNotificationService::class.java).apply {
                if (checkImmediately) action = ACTION_CHECK_NOW
            }
            runCatching {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    appCtx.startForegroundService(intent)
                } else {
                    appCtx.startService(intent)
                }
            }.onFailure {
                runCatching { appCtx.startService(intent) }
            }
        }
    }
}
