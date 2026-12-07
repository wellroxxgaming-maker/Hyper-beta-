package com.example.ai

import android.content.Context
import android.graphics.Bitmap
import android.util.Log
import com.example.data.AiWidgetCard
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.AspectRatio
import com.google.firebase.ai.type.ImageConfig
import com.google.firebase.ai.type.ImagePart
import com.google.firebase.ai.type.ImageSize
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ResponseModality
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream

private const val TAG = "AiStudioRepository"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L
private const val IMAGE_TIMEOUT_MS = 60_000L

private val TRANSIENT_HTTP_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_PHRASES = listOf(
    "unavailable", "overloaded", "high demand", "resource exhausted",
    "resource_exhausted", "quota", "rate limit", "too many requests", "deadline exceeded"
)

class AiStudioRepository(private val context: Context) {

    private val widgetSchema = Schema.obj(
        properties = mapOf(
            "title" to Schema.string(description = "Short punchy TV widget title (max 32 chars)"),
            "subtitle" to Schema.string(description = "Short 1-line subtitle (max 56 chars)"),
            "badge" to Schema.string(description = "Short 1-2 word badge like LIVING ROOM, MOVIE NIGHT, or MALAYALAM"),
            "accentHex" to Schema.string(description = "Bright hex color like #38BDF8 or #22C55E"),
            "lines" to Schema.array(
                items = Schema.string(),
                description = "Exactly 3 concise TV-readable bullet lines (max 65 chars each)"
            )
        )
    )

    private val systemPrompt = content {
        text(
            "You design clean, concise smart-TV home screen widgets for iHome Apple (Hyper TV Launcher Beta). " +
                "Respond in the same language requested by the user (supports English and Malayalam). " +
                "Keep all text brief and effortless to read from a living room couch."
        )
    }

    private fun widgetConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = widgetSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primaryWidgetModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = widgetConfig(ThinkingLevel.LOW),
            systemInstruction = systemPrompt
        )
    }

    private val fallbackWidgetModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = widgetConfig(ThinkingLevel.MINIMAL),
            systemInstruction = systemPrompt
        )
    }

    private val wallpaperImageModel: GenerativeModel by lazy {
        val config = generationConfig {
            responseModalities = listOf(ResponseModality.IMAGE)
            imageConfig = ImageConfig.builder()
                .setAspectRatio(AspectRatio.LANDSCAPE_16x9)
                .setImageSize(ImageSize.SIZE_1K)
                .build()
        }
        Firebase.ai.generativeModel(
            modelName = "gemini-nano-banana-2.1",
            generationConfig = config
        )
    }

    private fun isTransientFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val msg = e.message.orEmpty().lowercase()
            if ("app check" in msg || NON_TRANSIENT_HTTP_REGEX.containsMatchIn(msg)) return false
            return TRANSIENT_HTTP_REGEX.containsMatchIn(msg) ||
                TRANSIENT_PHRASES.any { it in msg }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out; falling back to gemini-3.5-flash-lite", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientFailure(e)) throw e
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    suspend fun generateAiWidget(prompt: String): AiWidgetCard {
        val jsonString = runWithFallback(primaryWidgetModel, fallbackWidgetModel) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(
                "Create a smart TV home widget card for this request: $prompt"
            ).collect { chunk ->
                buffer.append(chunk.text.orEmpty())
            }
            buffer.toString()
        }

        if (jsonString.isBlank()) {
            throw IllegalStateException("AI model returned an empty widget response.")
        }

        val json = JSONObject(jsonString)
        val title = json.optString("title", "TV Smart Card").take(40)
        val subtitle = json.optString("subtitle", "Generated for iHome Apple").take(72)
        val badge = json.optString("badge", "AI WIDGET").take(18)
        val accentStr = json.optString("accentHex", "#38BDF8")
        val accentLong = parseHexColor(accentStr)
        val linesArray = json.optJSONArray("lines")
        val lines = buildList {
            if (linesArray != null) {
                for (i in 0 until linesArray.length()) {
                    val line = linesArray.optString(i).trim()
                    if (line.isNotBlank()) add(line)
                }
            }
        }

        return AiWidgetCard(
            id = "ai_widget_${System.currentTimeMillis()}",
            title = title,
            subtitle = subtitle,
            badge = badge,
            accentHex = accentLong,
            lines = lines.take(3)
        )
    }

    suspend fun generateAndCacheWallpaper(prompt: String, lowRamSafe: Boolean): File {
        val fullPrompt = "Cinematic 16:9 television home screen wallpaper, clean uncluttered upper-left area for TV clock, " +
            "no text, no watermark, atmospheric lighting: $prompt"

        val bitmap = withTimeout(IMAGE_TIMEOUT_MS) {
            val response = wallpaperImageModel.generateContent(fullPrompt)
            response.candidates.firstOrNull()
                ?.content?.parts?.filterIsInstance<ImagePart>()
                ?.firstOrNull()
                ?.image
        } ?: throw IllegalStateException("No wallpaper image was returned by Gemini.")

        // Downscale safely for 1-2 GB TV boxes so cached wallpapers stay fast and OOM-free
        return withContext(Dispatchers.IO) {
            val maxW = if (lowRamSafe) 960 else 1280
            val maxH = if (lowRamSafe) 540 else 720
            val scaled = scaleDownSafely(bitmap, maxW, maxH)
            val wallDir = File(context.filesDir, "ai_wallpapers").apply { mkdirs() }
            // Keep cache compact (max 6 saved AI wallpapers)
            wallDir.listFiles()
                ?.sortedByDescending { it.lastModified() }
                ?.drop(5)
                ?.forEach { it.delete() }

            val outFile = File(wallDir, "ai_wall_${System.currentTimeMillis()}.jpg")
            FileOutputStream(outFile).use { fos ->
                scaled.compress(Bitmap.CompressFormat.JPEG, 86, fos)
            }
            if (scaled !== bitmap) scaled.recycle()
            bitmap.recycle()
            outFile
        }
    }

    private fun scaleDownSafely(src: Bitmap, maxW: Int, maxH: Int): Bitmap {
        if (src.width <= maxW && src.height <= maxH) return src
        val ratio = minOf(maxW.toFloat() / src.width, maxH.toFloat() / src.height)
        val targetW = (src.width * ratio).toInt().coerceAtLeast(1)
        val targetH = (src.height * ratio).toInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(src, targetW, targetH, true)
    }

    private val primaryTextModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = generationConfig {
                maxOutputTokens = 1024
                thinkingConfig = thinkingConfig { thinkingLevel = ThinkingLevel.LOW }
            },
            systemInstruction = content {
                text(
                    "You are the inbuilt TV AI Assistant for iHome Apple / Hyper TV Launcher Beta (by WELL ROXX GAMING). " +
                        "You fluently understand and reply in English, Malayalam (മലയാളം), and Hindi (हिन्दी). " +
                        "Keep answers concise (2-5 short sentences) so they are effortless to read on a TV screen or hear via TTS."
                )
            }
        )
    }

    private val fallbackTextModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = generationConfig {
                maxOutputTokens = 1024
                thinkingConfig = thinkingConfig { thinkingLevel = ThinkingLevel.MINIMAL }
            },
            systemInstruction = content {
                text(
                    "You are the inbuilt TV AI Assistant for iHome Apple. Support English, Malayalam, and Hindi. Be brief and clear."
                )
            }
        )
    }

    suspend fun askTvAssistant(prompt: String, localeTag: String): String {
        val langHint = when (localeTag) {
            "ml-IN" -> "Reply in natural Malayalam (മലയാളം)."
            "hi-IN" -> "Reply in natural Hindi (हिन्दी)."
            else -> "Reply in clear English."
        }
        val response = runWithFallback(primaryTextModel, fallbackTextModel) { model ->
            val sb = StringBuilder()
            model.generateContentStream("$langHint User TV request: $prompt").collect { chunk ->
                sb.append(chunk.text.orEmpty())
            }
            sb.toString().trim()
        }
        if (response.isBlank()) {
            throw IllegalStateException("AI assistant returned an empty response.")
        }
        return response
    }

    suspend fun analyzePackageForDebloat(packageName: String, appLabel: String, localeTag: String): String {
        val langHint = when (localeTag) {
            "ml-IN" -> "Reply in concise Malayalam."
            "hi-IN" -> "Reply in concise Hindi."
            else -> "Reply in concise English."
        }
        val prompt = "$langHint For an Android TV / Set-Top Box using Shizuku/Canta debloating, give a 2-sentence safety summary " +
            "for package \"$packageName\" ($appLabel): state whether it is SAFE, CAUTION, or DO NOT REMOVE, and what breaks if removed."
        return runWithFallback(primaryTextModel, fallbackTextModel) { model ->
            val sb = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                sb.append(chunk.text.orEmpty())
            }
            sb.toString().trim()
        }
    }

    private val tvActionSchema = Schema.obj(
        properties = mapOf(
            "action" to Schema.string(
                description = "One of: OPEN_APP, SEARCH_YOUTUBE, SEARCH_NETFLIX, OPEN_SETTINGS, TOGGLE_PARTY, TOGGLE_PERFORMANCE, OPEN_SCREENSAVER, CLEAN_TV, OPEN_REMAPPER, OPEN_DEBLOATER, OPEN_SHORTCUTS, SPEAK_ANSWER"
            ),
            "targetApp" to Schema.string(description = "Exact installed app name if action is OPEN_APP, else empty string"),
            "searchQuery" to Schema.string(description = "Search query for YouTube/SmartTube/Netflix if applicable, else empty string"),
            "replyText" to Schema.string(description = "Short friendly spoken reply (1-2 sentences) in the user's language")
        )
    )

    private val primaryActionModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = tvActionSchema
                maxOutputTokens = 1024
                thinkingConfig = thinkingConfig { thinkingLevel = ThinkingLevel.LOW }
            },
            systemInstruction = content {
                text(
                    "You are the inbuilt full-time Google Gemini TV Controller for iHome Apple / Hyper TV Launcher Beta. " +
                        "Understand English, Malayalam (മലയാളം), and Hindi (हिन्दी). Map user intent to exact TV actions " +
                        "(opening apps, playing songs/movies/news on YouTube/SmartTube/Netflix, toggling Party Mode, " +
                        "Performance Mode, Screen Saver, Clear Storage, Button Remapper, Debloater, or answering questions)."
                )
            }
        )
    }

    private val fallbackActionModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = tvActionSchema
                maxOutputTokens = 1024
                thinkingConfig = thinkingConfig { thinkingLevel = ThinkingLevel.MINIMAL }
            }
        )
    }

    suspend fun interpretTvCommandWithGemini(
        userPrompt: String,
        installedApps: List<String>,
        localeTag: String
    ): GeminiTvCommandResult {
        val langHint = when (localeTag) {
            "ml-IN" -> "Reply in natural Malayalam (മലയാളം)."
            "hi-IN" -> "Reply in natural Hindi (हिन्दी)."
            else -> "Reply in clear English."
        }
        val appsList = installedApps.take(45).joinToString(", ")
        val fullPrompt = "$langHint\nInstalled TV apps: [$appsList]\nUser command: \"$userPrompt\""
        val rawJson = runWithFallback(primaryActionModel, fallbackActionModel) { model ->
            val sb = StringBuilder()
            model.generateContentStream(fullPrompt).collect { chunk ->
                sb.append(chunk.text.orEmpty())
            }
            sb.toString().trim()
        }
        val obj = JSONObject(rawJson)
        return GeminiTvCommandResult(
            action = obj.optString("action", "SPEAK_ANSWER").uppercase(),
            targetApp = obj.optString("targetApp", "").trim(),
            searchQuery = obj.optString("searchQuery", "").trim(),
            replyText = obj.optString("replyText", "Done.").trim()
        )
    }

    data class GeminiTvCommandResult(
        val action: String,
        val targetApp: String,
        val searchQuery: String,
        val replyText: String
    )

    private val cinemaSceneSchema = Schema.obj(
        properties = mapOf(
            "sceneType" to Schema.string(
                description = "One of: AUTO_STANDARD, ROMANTIC_SLOW_MO, ACTION_KILLING, VEHICLE_CRASH_FLIP, DRAMATIC_BASS"
            ),
            "bassPercent" to Schema.integer(description = "Recommended deep bass boost 45..100"),
            "surroundPercent" to Schema.integer(description = "Recommended 3D room surround level 50..100"),
            "slowMoRate" to Schema.double(description = "Recommended playback speed: 0.75 for romantic/impact slow-mo, 0.85 for tense action, 1.0 for normal"),
            "shakeIntensity" to Schema.double(description = "Screen shake 0.0..1.0 (use 0.9-1.0 for car crash/vehicle flip, 0.4 for action/killing, 0.0 for romance)"),
            "reason" to Schema.string(description = "Short 1-sentence explanation of why this cinema lighting/audio/shake profile fits")
        )
    )

    private val primaryCinemaModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = cinemaSceneSchema
                maxOutputTokens = 512
                thinkingConfig = thinkingConfig { thinkingLevel = ThinkingLevel.LOW }
            },
            systemInstruction = content {
                text(
                    "You are the Real-Time Cinema Scene AI inside iHome Apple / SmartTube Cinema. " +
                        "Given a movie/video title or launched Android TV app name, predict the best Cinema Scene Profile: " +
                        "VEHICLE_CRASH_FLIP (car chases, vehicle flipping, stunts, crashes -> high bass, strong screen shake, amber/red flash), " +
                        "ACTION_KILLING (action movies, thriller fights, shooting/killing scenes -> deep bass, crimson edge light, moderate shake), " +
                        "ROMANTIC_SLOW_MO (romantic scenes, love songs, emotional drama -> rose-gold glow, smooth 0.75x slow motion, warm surround), " +
                        "DRAMATIC_BASS (music/concerts/intense drama), or AUTO_STANDARD."
                )
            }
        )
    }

    private val fallbackCinemaModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = cinemaSceneSchema
                maxOutputTokens = 512
                thinkingConfig = thinkingConfig { thinkingLevel = ThinkingLevel.MINIMAL }
            }
        )
    }

    data class GeminiCinemaProfile(
        val sceneType: com.example.data.CinemaSceneType,
        val bassPercent: Int,
        val surroundPercent: Int,
        val slowMoRate: Float,
        val shakeIntensity: Float,
        val reason: String
    )

    suspend fun analyzeCinemaSceneWithGemini(
        mediaTitle: String,
        appLabel: String,
        localeTag: String
    ): GeminiCinemaProfile {
        val langHint = when (localeTag) {
            "ml-IN" -> "Write 'reason' in brief Malayalam or English."
            "hi-IN" -> "Write 'reason' in brief Hindi or English."
            else -> "Write 'reason' in brief English."
        }
        val prompt = "$langHint Active TV App: \"$appLabel\". Playing Video/Query: \"$mediaTitle\". Pick the exact CinemaSceneType and audio/lighting/shake profile."
        val rawJson = runWithFallback(primaryCinemaModel, fallbackCinemaModel) { model ->
            val sb = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                sb.append(chunk.text.orEmpty())
            }
            sb.toString().trim()
        }
        val obj = JSONObject(rawJson)
        val sceneName = obj.optString("sceneType", "AUTO_STANDARD").uppercase()
        val parsedScene = com.example.data.CinemaSceneType.entries.firstOrNull { it.name == sceneName }
            ?: com.example.data.CinemaSceneType.AUTO_STANDARD
        return GeminiCinemaProfile(
            sceneType = parsedScene,
            bassPercent = obj.optInt("bassPercent", 82).coerceIn(40, 100),
            surroundPercent = obj.optInt("surroundPercent", 85).coerceIn(45, 100),
            slowMoRate = obj.optDouble("slowMoRate", parsedScene.recommendedSlowMoRate.toDouble()).toFloat().coerceIn(0.5f, 1.25f),
            shakeIntensity = obj.optDouble("shakeIntensity", parsedScene.shakeIntensity.toDouble()).toFloat().coerceIn(0f, 1f),
            reason = obj.optString("reason", "${parsedScene.label} profile active for $appLabel.").trim()
        )
    }

    private fun parseHexColor(hex: String): Long {
        return try {
            val clean = hex.trim().removePrefix("#")
            when (clean.length) {
                6 -> ("FF$clean").toLong(16)
                8 -> clean.toLong(16)
                else -> 0xFF38BDF8
            }
        } catch (_: Exception) {
            0xFF38BDF8
        }
    }
}
