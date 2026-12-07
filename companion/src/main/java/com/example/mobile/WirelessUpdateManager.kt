package com.example.mobile

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.ServerSocket
import java.net.URL

data class RemoteReleaseInfo(
    val versionTag: String,
    val title: String,
    val notes: String,
    val downloadUrl: String,
    val hasNewerUpdate: Boolean
)

data class LocalApkMetadata(
    val uriString: String,
    val displayName: String,
    val sizeMb: Double
)

class WirelessUpdateManager(private val context: Context) {

    private var serverSocket: ServerSocket? = null
    private var serverJob: Job? = null

    suspend fun checkLatestRelease(
        feedUrl: String,
        currentVersion: String
    ): Result<RemoteReleaseInfo> = withContext(Dispatchers.IO) {
        runCatching {
            val targetUrl = feedUrl.trim().ifBlank {
                "https://api.github.com/repos/wellroxxgaming/ihome-apple/releases/latest"
            }
            val conn = (URL(targetUrl).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 6000
                readTimeout = 6000
                setRequestProperty("Accept", "application/vnd.github+json")
                setRequestProperty("User-Agent", "iHome-Remote-Companion/1.0")
            }
            val code = conn.responseCode
            val body = runCatching {
                val stream = if (code in 200..299) conn.inputStream else conn.errorStream
                stream?.bufferedReader()?.use { it.readText() }.orEmpty()
            }.getOrDefault("")
            conn.disconnect()

            if (code !in 200..299 || body.isBlank()) {
                throw IllegalStateException("Feed returned HTTP $code — you can still pick any APK file below to push via Wireless Debugging.")
            }

            val json = JSONObject(body)
            val tag = json.optString("tag_name")
                .ifBlank { json.optString("version", currentVersion) }
            val title = json.optString("name")
                .ifBlank { "iHome Apple TV $tag" }
            val notes = json.optString("body")
                .ifBlank { json.optString("notes", "Latest WELL ROXX GAMING TV release.") }
                .take(360)

            var apkUrl = json.optString("download_url")
                .ifBlank { json.optString("html_url", "https://github.com/wellroxxgaming/ihome-apple/releases") }
            val assets = json.optJSONArray("assets")
            if (assets != null) {
                for (i in 0 until assets.length()) {
                    val asset = assets.optJSONObject(i) ?: continue
                    val assetName = asset.optString("name")
                    if (assetName.endsWith(".apk", ignoreCase = true)) {
                        apkUrl = asset.optString("browser_download_url", apkUrl)
                        break
                    }
                }
            }

            val isNewer = tag.isNotBlank() &&
                !tag.equals(currentVersion, ignoreCase = true) &&
                !tag.removePrefix("v").equals(currentVersion.removePrefix("v"), ignoreCase = true)

            RemoteReleaseInfo(
                versionTag = tag,
                title = title,
                notes = notes,
                downloadUrl = apkUrl,
                hasNewerUpdate = isNewer
            )
        }
    }

    fun inspectPickedApk(uri: Uri): LocalApkMetadata {
        var displayName = "iHome-Apple-Update.apk"
        var sizeBytes = 0L
        runCatching {
            context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
                    if (nameIdx >= 0) {
                        displayName = cursor.getString(nameIdx)?.ifBlank { displayName } ?: displayName
                    }
                    if (sizeIdx >= 0) {
                        sizeBytes = cursor.getLong(sizeIdx).coerceAtLeast(0L)
                    }
                }
            }
        }
        val sizeMb = sizeBytes / (1024.0 * 1024.0)
        return LocalApkMetadata(
            uriString = uri.toString(),
            displayName = displayName,
            sizeMb = sizeMb
        )
    }

    fun startLanApkServer(
        scope: CoroutineScope,
        apkUri: Uri,
        localPhoneIp: String,
        port: Int = 8765,
        onServingProgress: (String) -> Unit
    ): Result<String> {
        stopLanApkServer()
        if (localPhoneIp.startsWith("Offline") || localPhoneIp.startsWith("Checking")) {
            return Result.failure(IllegalStateException("Connect phone to the same Wi-Fi or Hotspot as your TV"))
        }
        return runCatching {
            val socket = ServerSocket(port)
            serverSocket = socket
            val lanUrl = "http://$localPhoneIp:$port/ihome-update.apk"

            serverJob = scope.launch(Dispatchers.IO) {
                while (isActive && !socket.isClosed) {
                    val client = runCatching { socket.accept() }.getOrNull() ?: break
                    launch(Dispatchers.IO) {
                        runCatching {
                            client.use { c ->
                                val reader = BufferedReader(InputStreamReader(c.getInputStream()))
                                reader.readLine()
                                val apkBytes = context.contentResolver.openInputStream(apkUri)?.use { it.readBytes() }
                                val out = c.getOutputStream()
                                if (apkBytes != null) {
                                    val header = buildString {
                                        append("HTTP/1.1 200 OK\r\n")
                                        append("Content-Type: application/vnd.android.package-archive\r\n")
                                        append("Content-Length: ${apkBytes.size}\r\n")
                                        append("Content-Disposition: attachment; filename=\"ihome-update.apk\"\r\n")
                                        append("Connection: close\r\n\r\n")
                                    }
                                    out.write(header.toByteArray(Charsets.US_ASCII))
                                    out.write(apkBytes)
                                    out.flush()
                                    onServingProgress("TV downloaded update APK (${apkBytes.size / (1024 * 1024)} MB)")
                                } else {
                                    out.write("HTTP/1.1 404 Not Found\r\nConnection: close\r\n\r\n".toByteArray())
                                    out.flush()
                                }
                            }
                        }
                    }
                }
            }
            lanUrl
        }
    }

    fun stopLanApkServer() {
        runCatching { serverSocket?.close() }
        serverSocket = null
        serverJob?.cancel()
        serverJob = null
    }
}
