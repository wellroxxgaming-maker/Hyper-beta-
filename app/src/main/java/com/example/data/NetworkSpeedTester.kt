package com.example.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.URL
import kotlin.math.abs

/**
 * Real HTTPS internet latency (ping/jitter) and download throughput checker
 * optimized for Android TV & low-RAM set-top boxes.
 */
class NetworkSpeedTester {

    suspend fun runSpeedTest(
        lowRamSafe: Boolean,
        onProgress: (SpeedTestState) -> Unit
    ): SpeedTestState = withContext(Dispatchers.IO) {
        var current = SpeedTestState(
            isRunning = true,
            phaseLabel = "Measuring Ping...",
            progress = 0.08f,
            serverLabel = "Cloudflare Edge"
        )
        onProgress(current)

        // 1. Real Latency (Ping + Jitter) over 3 quick HTTPS probes
        val pingSamples = mutableListOf<Long>()
        val pingEndpoints = listOf(
            "https://connectivitycheck.gstatic.com/generate_204",
            "https://speed.cloudflare.com/__down?bytes=1"
        )
        for (attempt in 0 until 3) {
            if (!currentCoroutineContext().isActive) return@withContext current.copy(isRunning = false)
            val urlStr = pingEndpoints[attempt % pingEndpoints.size]
            val rtt = measureSinglePingMs(urlStr)
            if (rtt != null) pingSamples.add(rtt)
            current = current.copy(
                progress = 0.10f + (attempt + 1) * 0.08f,
                pingMs = pingSamples.minOrNull()?.toInt()
            )
            onProgress(current)
        }

        if (pingSamples.isEmpty()) {
            val err = current.copy(
                isRunning = false,
                phaseLabel = "Offline",
                progress = 0f,
                errorMessage = "Unable to reach test server. Check Wi-Fi or Ethernet connection."
            )
            onProgress(err)
            return@withContext err
        }

        val sortedPings = pingSamples.sorted()
        val medianPing = sortedPings[sortedPings.size / 2].toInt()
        val jitter = if (pingSamples.size >= 2) {
            pingSamples.zipWithNext { a, b -> abs(a - b) }.average().toInt()
        } else {
            1
        }

        current = current.copy(
            phaseLabel = "Testing Download Speed...",
            pingMs = medianPing,
            jitterMs = jitter,
            progress = 0.35f
        )
        onProgress(current)

        // 2. Real Download Throughput Test
        val targetBytes = if (lowRamSafe) 2_500_000 else 6_000_000
        val downloadUrls = listOf(
            "https://speed.cloudflare.com/__down?bytes=$targetBytes" to "Cloudflare Edge",
            "https://proof.ovh.net/files/1Mb.dat" to "OVH Public Mirror"
        )

        var measuredMbps: Float? = null
        var usedServer = "Cloudflare Edge"

        for ((urlStr, label) in downloadUrls) {
            if (!currentCoroutineContext().isActive) return@withContext current.copy(isRunning = false)
            val result = measureDownloadMbps(
                urlStr = urlStr,
                expectedBytes = targetBytes.toLong(),
                maxDurationMs = 6_500L
            ) { liveMbps, fraction ->
                current = current.copy(
                    liveMbps = liveMbps,
                    progress = (0.35f + fraction * 0.62f).coerceIn(0.35f, 0.98f),
                    serverLabel = label
                )
                onProgress(current)
            }
            if (result != null && result > 0f) {
                measuredMbps = result
                usedServer = label
                break
            }
        }

        val finalState = if (measuredMbps != null) {
            current.copy(
                isRunning = false,
                phaseLabel = "Test Complete",
                progress = 1f,
                liveMbps = measuredMbps,
                downloadMbps = measuredMbps,
                serverLabel = usedServer,
                errorMessage = null
            )
        } else {
            current.copy(
                isRunning = false,
                phaseLabel = "Download Blocked",
                progress = 1f,
                errorMessage = "Ping succeeded (${medianPing} ms) but download test server timed out."
            )
        }
        onProgress(finalState)
        finalState
    }

    private fun measureSinglePingMs(urlStr: String): Long? {
        var conn: HttpURLConnection? = null
        return try {
            val startNs = System.nanoTime()
            conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 3_500
                readTimeout = 3_500
                useCaches = false
                setRequestProperty("Cache-Control", "no-cache")
            }
            val code = conn.responseCode
            val elapsedMs = ((System.nanoTime() - startNs) / 1_000_000L).coerceAtLeast(1L)
            if (code in 200..399) elapsedMs else null
        } catch (_: Exception) {
            null
        } finally {
            conn?.disconnect()
        }
    }

    private suspend fun measureDownloadMbps(
        urlStr: String,
        expectedBytes: Long,
        maxDurationMs: Long,
        onSample: (Float, Float) -> Unit
    ): Float? {
        var conn: HttpURLConnection? = null
        var input: InputStream? = null
        return try {
            conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 4_500
                readTimeout = 5_000
                useCaches = false
                setRequestProperty("Cache-Control", "no-cache")
                setRequestProperty("Accept-Encoding", "identity")
            }
            if (conn.responseCode !in 200..299) return null

            input = conn.inputStream
            val buffer = ByteArray(16 * 1024)
            var totalBytes = 0L
            val startNs = System.nanoTime()
            var lastEmitNs = startNs

            while (currentCoroutineContext().isActive) {
                val read = input.read(buffer)
                if (read <= 0) break
                totalBytes += read

                val nowNs = System.nanoTime()
                val elapsedMs = (nowNs - startNs) / 1_000_000L
                if (nowNs - lastEmitNs >= 140_000_000L && elapsedMs > 40L) {
                    val seconds = (nowNs - startNs) / 1_000_000_000.0
                    val mbps = ((totalBytes * 8.0) / (seconds * 1_000_000.0)).toFloat()
                    val bySize = (totalBytes.toFloat() / expectedBytes.toFloat()).coerceIn(0f, 1f)
                    val byTime = (elapsedMs.toFloat() / maxDurationMs.toFloat()).coerceIn(0f, 1f)
                    onSample(mbps, maxOf(bySize, byTime))
                    lastEmitNs = nowNs
                }
                if (elapsedMs >= maxDurationMs) break
            }

            val totalSeconds = ((System.nanoTime() - startNs) / 1_000_000_000.0).coerceAtLeast(0.05)
            if (totalBytes <= 0L) null else ((totalBytes * 8.0) / (totalSeconds * 1_000_000.0)).toFloat()
        } catch (_: Exception) {
            null
        } finally {
            runCatching { input?.close() }
            conn?.disconnect()
        }
    }
}
