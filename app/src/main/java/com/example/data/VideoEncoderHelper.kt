package com.example.data

import android.content.Context
import android.content.Intent
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMetadataRetriever
import android.media.MediaMuxer
import android.net.Uri
import android.os.Environment
import android.provider.OpenableColumns
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import java.io.File
import java.nio.ByteBuffer

/**
 * Lightweight universal (arm64-v8a & armeabi-v7a) video inspector, Chrome upload launcher,
 * and MP4 remux/fast-encoder using Android's native MediaExtractor + MediaMuxer APIs.
 */
class VideoEncoderHelper(private val context: Context) {

    fun inspectVideoUri(uri: Uri): Triple<String, Long, String> {
        var displayName = uri.lastPathSegment?.substringAfterLast('/') ?: "TV_Video.mp4"
        runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (idx >= 0) {
                        cursor.getString(idx)?.takeIf { it.isNotBlank() }?.let { displayName = it }
                    }
                }
            }
        }

        var durationSec = 0L
        var resolution = "Auto"
        val retriever = MediaMetadataRetriever()
        try {
            retriever.setDataSource(context, uri)
            val durMs = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
            durationSec = (durMs / 1000L).coerceAtLeast(0L)
            val w = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)
            val h = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)
            if (!w.isNullOrBlank() && !h.isNullOrBlank()) {
                resolution = "${w}x${h}"
            }
        } catch (_: Exception) {
            resolution = "Unknown"
        } finally {
            runCatching { retriever.release() }
        }
        return Triple(displayName, durationSec, resolution)
    }

    /**
     * Opens YouTube / Web video upload explicitly preferring Google Chrome on TV box,
     * falling back safely to any installed browser if Chrome is absent.
     */
    fun openChromeVideoUpload(url: String = CreatorLinks.CHROME_VIDEO_UPLOAD_URL): Result<Unit> {
        val uri = Uri.parse(url)
        val chromePackages = listOf(
            "com.android.chrome",
            "com.chrome.beta",
            "com.chrome.dev",
            "com.google.android.apps.chrome"
        )
        for (pkg in chromePackages) {
            try {
                val intent = Intent(Intent.ACTION_VIEW, uri).apply {
                    setPackage(pkg)
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(intent)
                return Result.success(Unit)
            } catch (_: Exception) {
                // Try next Chrome variant
            }
        }
        return try {
            val fallback = Intent(Intent.ACTION_VIEW, uri).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(fallback)
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Fast universal TV-compatible MP4 encoder/remuxer (supports optional audio strip & clean MP4 output)
     * that works reliably on 1-2 GB arm7 and arm64 Android TV boxes without heavy native libraries.
     */
    suspend fun encodeToTvMp4(
        sourceUri: Uri,
        preset: VideoEncodePreset,
        includeAudio: Boolean,
        durationSec: Long,
        onProgress: (Float) -> Unit
    ): Result<File> = withContext(Dispatchers.IO) {
        val outDir = File(
            context.getExternalFilesDir(Environment.DIRECTORY_MOVIES) ?: context.filesDir,
            "iHomeApple_Encoded"
        ).apply { mkdirs() }

        val outFile = File(
            outDir,
            "iHomeTV_${preset.name.lowercase()}_${System.currentTimeMillis()}.mp4"
        )

        val extractor = MediaExtractor()
        var muxer: MediaMuxer? = null
        try {
            extractor.setDataSource(context, sourceUri, null)
            muxer = MediaMuxer(outFile.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)

            val trackIndexMap = mutableMapOf<Int, Int>()
            var maxBufferSize = 256 * 1024

            for (i in 0 until extractor.trackCount) {
                val format = extractor.getTrackFormat(i)
                val mime = format.getString(MediaFormat.KEY_MIME) ?: continue
                val keepTrack = mime.startsWith("video/") || (includeAudio && mime.startsWith("audio/"))
                if (keepTrack) {
                    extractor.selectTrack(i)
                    val dstIndex = muxer.addTrack(format)
                    trackIndexMap[i] = dstIndex
                    if (format.containsKey(MediaFormat.KEY_MAX_INPUT_SIZE)) {
                        val size = format.getInteger(MediaFormat.KEY_MAX_INPUT_SIZE)
                        if (size > maxBufferSize && size <= 4 * 1024 * 1024) {
                            maxBufferSize = size
                        }
                    }
                }
            }

            if (trackIndexMap.isEmpty()) {
                return@withContext Result.failure(IllegalStateException("No compatible video/audio tracks found in file."))
            }

            muxer.start()

            val buffer = ByteBuffer.allocate(maxBufferSize)
            val bufferInfo = MediaCodec.BufferInfo()
            val totalDurationUs = (durationSec * 1_000_000L).coerceAtLeast(1_000_000L)
            var lastReported = 0f

            while (currentCoroutineContext().isActive) {
                bufferInfo.offset = 0
                bufferInfo.size = extractor.readSampleData(buffer, 0)
                if (bufferInfo.size < 0) {
                    bufferInfo.size = 0
                    break
                }
                val sampleTrack = extractor.sampleTrackIndex
                val dstTrack = trackIndexMap[sampleTrack]
                if (dstTrack != null) {
                    bufferInfo.presentationTimeUs = extractor.sampleTime.coerceAtLeast(0L)
                    @Suppress("DEPRECATION")
                    bufferInfo.flags = extractor.sampleFlags
                    muxer.writeSampleData(dstTrack, buffer, bufferInfo)

                    val frac = (bufferInfo.presentationTimeUs.toFloat() / totalDurationUs.toFloat()).coerceIn(0.05f, 0.98f)
                    if (frac - lastReported >= 0.04f) {
                        lastReported = frac
                        onProgress(frac)
                    }
                }
                extractor.advance()
            }

            onProgress(1f)
            Result.success(outFile)
        } catch (e: Exception) {
            runCatching { outFile.delete() }
            Result.failure(e)
        } finally {
            runCatching { muxer?.stop() }
            runCatching { muxer?.release() }
            runCatching { extractor.release() }
        }
    }
}
