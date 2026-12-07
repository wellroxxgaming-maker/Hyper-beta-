package com.example.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.RectF
import android.graphics.Shader
import android.media.AudioManager
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.provider.Settings
import android.util.Log
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import com.example.MainActivity
import com.example.R
import com.example.data.AudioBeatVisualizerEngine
import com.example.data.CinemaSceneType
import com.example.data.EdgeLightingStyle
import kotlin.math.cos
import kotlin.math.sin

private const val TAG = "EdgeOverlayService"
private const val CHANNEL_ID = "ihome_edge_lighting_channel"
private const val NOTIFICATION_ID = 7041

/**
 * Cross-App AI Cinema Lighting, Scene Detector & Crash-Shake Shockwave Overlay Service.
 * Runs cleanly over ANY app opened from iHome Apple (SmartTube, YouTube, Netflix, Prime, etc.):
 * - Non-focusable, non-touchable translucent perimeter glow + shockwave border.
 * - Real-time Audio-Transient Scene AI (detects Car Crash/Flip bass spikes, Action/Killing beats, Romantic calm).
 * - Triggers real border shockwave shake & impact flashes on Vehicle Crash/Flip scenes without blocking controls.
 */
class EdgeLightingOverlayService : Service() {

    private var windowManager: WindowManager? = null
    private var overlayView: EdgeGlowView? = null
    private val mainHandler = Handler(Looper.getMainLooper())
    private var audioManager: AudioManager? = null
    private val beatVisualizer = AudioBeatVisualizerEngine()

    private var style: EdgeLightingStyle = EdgeLightingStyle.DYNAMIC_FOCUS
    private var accentColor: Int = Color.parseColor("#38BDF8")
    private var cinemaScene: CinemaSceneType = CinemaSceneType.AUTO_STANDARD
    private var cinemaAiAuto: Boolean = true
    private var crashShakeEnabled: Boolean = true
    private var detectedAppLabel: String = "iHome Apple"
    private var hudVisibleUntilMs: Long = 0L
    private var lowRamSafe: Boolean = false
    private var isRunning = false
    private var frameStep = 0L

    private val tickRunnable = object : Runnable {
        override fun run() {
            if (!isRunning) return
            val musicActive = runCatching { audioManager?.isMusicActive == true }.getOrDefault(false)
            val liveBeat = beatVisualizer.beatLevel.value
            val liveBass = beatVisualizer.bassImpactLevel.value
            val liveDetectedScene = if (cinemaAiAuto && beatVisualizer.isLiveAudioReactive.value) {
                val autoScene = beatVisualizer.detectedAudioScene.value
                if (autoScene != CinemaSceneType.AUTO_STANDARD) autoScene else cinemaScene
            } else {
                cinemaScene
            }

            if (liveDetectedScene != cinemaScene && liveDetectedScene != CinemaSceneType.AUTO_STANDARD) {
                hudVisibleUntilMs = System.currentTimeMillis() + 3_200L
            }

            val shakeStrength = if (crashShakeEnabled) {
                when (liveDetectedScene) {
                    CinemaSceneType.VEHICLE_CRASH_FLIP -> (0.85f + liveBass * 0.35f).coerceIn(0f, 1.2f)
                    CinemaSceneType.ACTION_KILLING -> (0.30f + liveBass * 0.32f).coerceIn(0f, 0.7f)
                    else -> 0f
                }
            } else 0f

            overlayView?.updateFrame(
                step = frameStep++,
                style = style,
                accentColor = accentColor,
                isAudioPlaying = musicActive || liveBeat > 0.1f,
                beatLevel = liveBeat,
                scene = liveDetectedScene,
                shakeIntensity = shakeStrength,
                hudBadge = if (System.currentTimeMillis() < hudVisibleUntilMs) {
                    "${liveDetectedScene.badge} • $detectedAppLabel"
                } else ""
            )

            val frameDelayMs = if (lowRamSafe) 72L else 34L
            mainHandler.postDelayed(this, frameDelayMs)
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        windowManager = getSystemService(Context.WINDOW_SERVICE) as? WindowManager
        audioManager = getSystemService(Context.AUDIO_SERVICE) as? AudioManager
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopSelf()
            return START_NOT_STICKY
        }

        if (!canDrawOverlay(this)) {
            Log.w(TAG, "SYSTEM_ALERT_WINDOW not granted; stopping overlay service cleanly.")
            stopSelf()
            return START_NOT_STICKY
        }

        intent?.getStringExtra(EXTRA_STYLE)?.let { styleName ->
            style = EdgeLightingStyle.entries.firstOrNull { it.name == styleName } ?: style
        }
        if (intent?.hasExtra(EXTRA_ACCENT_COLOR) == true) {
            accentColor = intent.getIntExtra(EXTRA_ACCENT_COLOR, accentColor)
        }
        intent?.getStringExtra(EXTRA_CINEMA_SCENE)?.let { sceneName ->
            val parsed = CinemaSceneType.entries.firstOrNull { it.name == sceneName }
            if (parsed != null) {
                if (parsed != cinemaScene) {
                    hudVisibleUntilMs = System.currentTimeMillis() + 3_500L
                }
                cinemaScene = parsed
            }
        }
        intent?.getStringExtra(EXTRA_DETECTED_APP)?.takeIf { it.isNotBlank() }?.let { app ->
            if (app != detectedAppLabel) {
                detectedAppLabel = app
                hudVisibleUntilMs = System.currentTimeMillis() + 3_500L
            }
        }
        if (intent?.hasExtra(EXTRA_CINEMA_AI_AUTO) == true) {
            cinemaAiAuto = intent.getBooleanExtra(EXTRA_CINEMA_AI_AUTO, true)
        }
        if (intent?.hasExtra(EXTRA_CRASH_SHAKE) == true) {
            crashShakeEnabled = intent.getBooleanExtra(EXTRA_CRASH_SHAKE, true)
        }
        lowRamSafe = intent?.getBooleanExtra(EXTRA_LOW_RAM, false) ?: lowRamSafe

        beatVisualizer.setActive(cinemaAiAuto && !lowRamSafe)
        startForegroundSafely()
        attachOverlaySafely()

        if (!isRunning) {
            isRunning = true
            mainHandler.post(tickRunnable)
        }

        return START_STICKY
    }

    override fun onDestroy() {
        isRunning = false
        mainHandler.removeCallbacks(tickRunnable)
        beatVisualizer.stop()
        removeOverlaySafely()
        super.onDestroy()
    }

    private fun startForegroundSafely() {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val nm = getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    "iHome Apple AI Cinema Lighting",
                    NotificationManager.IMPORTANCE_MIN
                ).apply {
                    description = "AI Cinema edge lighting, audio surround & scene impact across TV apps"
                    setShowBadge(false)
                }
                nm?.createNotificationChannel(channel)
            }

            val launchIntent = Intent(this, MainActivity::class.java)
            val pendingIntent = PendingIntent.getActivity(
                this,
                0,
                launchIntent,
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
            )

            val builder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                Notification.Builder(this, CHANNEL_ID)
            } else {
                @Suppress("DEPRECATION")
                Notification.Builder(this)
            }

            val notification = builder
                .setContentTitle("iHome Apple AI Cinema Active")
                .setContentText("Scene Lighting & Impact Engine active over $detectedAppLabel")
                .setSmallIcon(R.mipmap.ic_launcher)
                .setContentIntent(pendingIntent)
                .setOngoing(true)
                .build()

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                startForeground(
                    NOTIFICATION_ID,
                    notification,
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
                )
            } else {
                startForeground(NOTIFICATION_ID, notification)
            }
        } catch (e: Exception) {
            Log.e(TAG, "Unable to promote EdgeLightingOverlayService to foreground", e)
        }
    }

    private fun attachOverlaySafely() {
        if (overlayView != null) return
        try {
            val view = EdgeGlowView(this)
            val layoutType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
            } else {
                @Suppress("DEPRECATION")
                WindowManager.LayoutParams.TYPE_PHONE
            }

            val params = WindowManager.LayoutParams(
                WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.MATCH_PARENT,
                layoutType,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                    WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                    WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                    WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
                PixelFormat.TRANSLUCENT
            ).apply {
                gravity = Gravity.TOP or Gravity.START
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    layoutInDisplayCutoutMode =
                        WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
                }
            }

            windowManager?.addView(view, params)
            overlayView = view
        } catch (e: Exception) {
            Log.e(TAG, "Failed to attach edge lighting overlay view", e)
            stopSelf()
        }
    }

    private fun removeOverlaySafely() {
        overlayView?.let { view ->
            runCatching { windowManager?.removeViewImmediate(view) }
        }
        overlayView = null
    }

    private class EdgeGlowView(context: Context) : View(context) {
        private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        private val railPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
        }
        private val hudBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(205, 10, 10, 10)
        }
        private val hudBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 2f
            color = Color.argb(150, 255, 255, 255)
        }
        private val hudTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 24f
            isFakeBoldText = true
        }
        private val hudRect = RectF()

        private var primaryColor: Int = Color.parseColor("#38BDF8")
        private var secondaryColor: Int = Color.parseColor("#00F5B8")
        private var alphaScale: Float = 0.42f
        private var shakeX: Float = 0f
        private var shakeY: Float = 0f
        private var impactPulse: Float = 0f
        private var hudBadgeText: String = ""

        fun updateFrame(
            step: Long,
            style: EdgeLightingStyle,
            accentColor: Int,
            isAudioPlaying: Boolean,
            beatLevel: Float,
            scene: CinemaSceneType,
            shakeIntensity: Float,
            hudBadge: String
        ) {
            hudBadgeText = hudBadge
            val phase = (step % 360L).toFloat()
            val pulseWave = ((sin(step * if (isAudioPlaying) 0.24 else 0.08) + 1.0) * 0.5).toFloat()
            impactPulse = (shakeIntensity * ((sin(step * 1.35) + 1.0) * 0.5).toFloat()).coerceIn(0f, 1f)

            // Real Screen-Shake Shockwave offset on vehicle crash / heavy action
            if (shakeIntensity > 0.05f) {
                val amp = 14f * shakeIntensity
                shakeX = (sin(step * 2.7) * amp).toFloat()
                shakeY = (cos(step * 3.1) * amp * 0.72f).toFloat()
            } else {
                shakeX = 0f
                shakeY = 0f
            }

            alphaScale = when (scene) {
                CinemaSceneType.VEHICLE_CRASH_FLIP -> (0.58f + impactPulse * 0.40f).coerceIn(0.45f, 0.96f)
                CinemaSceneType.ACTION_KILLING -> (0.48f + beatLevel * 0.38f).coerceIn(0.38f, 0.88f)
                CinemaSceneType.ROMANTIC_SLOW_MO -> (0.34f + ((sin(step * 0.06) + 1.0) * 0.14).toFloat())
                else -> if (isAudioPlaying) {
                    (0.36f + pulseWave * 0.30f + beatLevel * 0.25f).coerceIn(0.28f, 0.90f)
                } else {
                    0.24f + pulseWave * 0.20f
                }
            }

            if (scene != CinemaSceneType.AUTO_STANDARD) {
                primaryColor = scene.accentHex.toInt()
                secondaryColor = scene.secondaryHex.toInt()
            } else {
                when (style) {
                    EdgeLightingStyle.PARTY_BREATHING, EdgeLightingStyle.COLOR_LOOP -> {
                        primaryColor = Color.HSVToColor(floatArrayOf((phase * 2.2f) % 360f, 0.88f, 1f))
                        secondaryColor = Color.HSVToColor(floatArrayOf(((phase * 2.2f) + 115f) % 360f, 0.88f, 1f))
                    }
                    EdgeLightingStyle.AUDIO_PULSE -> {
                        val hueSpeed = if (isAudioPlaying) 4.4f else 0.9f
                        primaryColor = Color.HSVToColor(floatArrayOf((phase * hueSpeed) % 360f, 0.92f, 1f))
                        secondaryColor = Color.HSVToColor(floatArrayOf(((phase * hueSpeed) + 145f) % 360f, 0.92f, 1f))
                    }
                    EdgeLightingStyle.CYBER_CYAN -> {
                        primaryColor = Color.parseColor("#00F5B8")
                        secondaryColor = if (isAudioPlaying) Color.parseColor("#38BDF8") else Color.parseColor("#3B82F6")
                    }
                    EdgeLightingStyle.DYNAMIC_FOCUS -> {
                        primaryColor = accentColor
                        secondaryColor = if (isAudioPlaying) {
                            Color.HSVToColor(floatArrayOf((phase * 3f) % 360f, 0.84f, 1f))
                        } else {
                            Color.HSVToColor(floatArrayOf((phase * 1.1f) % 360f, 0.65f, 1f))
                        }
                    }
                    EdgeLightingStyle.RAINBOW_CUSTOM -> {
                        primaryColor = accentColor
                        val hsv = FloatArray(3)
                        Color.colorToHSV(accentColor, hsv)
                        secondaryColor = Color.HSVToColor(floatArrayOf((hsv[0] + if (isAudioPlaying) phase * 2f else 48f) % 360f, 0.9f, 1f))
                    }
                }
            }
            invalidate()
        }

        override fun onDraw(canvas: Canvas) {
            super.onDraw(canvas)
            val w = width.toFloat()
            val h = height.toFloat()
            if (w <= 0f || h <= 0f) return

            canvas.save()
            canvas.translate(shakeX, shakeY)

            val bandBoost = 1f + impactPulse * 0.65f
            val band = (minOf(w, h) * 0.044f * bandBoost).coerceIn(16f, 58f)
            val topAlpha = (alphaScale * 225).toInt().coerceIn(30, 230)
            val bottomAlpha = (alphaScale * 255).toInt().coerceIn(38, 245)

            val topCol = Color.argb(topAlpha, Color.red(primaryColor), Color.green(primaryColor), Color.blue(primaryColor))
            val botCol = Color.argb(bottomAlpha, Color.red(secondaryColor), Color.green(secondaryColor), Color.blue(secondaryColor))

            paint.shader = LinearGradient(0f, 0f, 0f, band, topCol, Color.TRANSPARENT, Shader.TileMode.CLAMP)
            canvas.drawRect(0f, 0f, w, band, paint)

            paint.shader = LinearGradient(0f, h - band * 1.25f, 0f, h, Color.TRANSPARENT, botCol, Shader.TileMode.CLAMP)
            canvas.drawRect(0f, h - band * 1.25f, w, h, paint)

            paint.shader = LinearGradient(0f, 0f, band, 0f, topCol, Color.TRANSPARENT, Shader.TileMode.CLAMP)
            canvas.drawRect(0f, 0f, band, h, paint)

            paint.shader = LinearGradient(w - band, 0f, w, 0f, Color.TRANSPARENT, botCol, Shader.TileMode.CLAMP)
            canvas.drawRect(w - band, 0f, w, h, paint)

            val railStroke = (minOf(w, h) * (0.0055f + impactPulse * 0.006f)).coerceIn(3f, 12f)
            railPaint.strokeWidth = railStroke
            railPaint.shader = LinearGradient(0f, 0f, w, h, primaryColor, secondaryColor, Shader.TileMode.CLAMP)
            val half = railStroke / 2f
            canvas.drawRect(half, half, w - half, h - half, railPaint)

            canvas.restore()

            // Brief subtle corner AI Scene HUD Pill when scene or app changes
            if (hudBadgeText.isNotBlank()) {
                val textW = hudTextPaint.measureText(hudBadgeText)
                val padX = 22f
                val padY = 14f
                val left = 28f
                val top = 26f
                hudRect.set(left, top, left + textW + padX * 2f, top + 34f + padY)
                canvas.drawRoundRect(hudRect, 20f, 20f, hudBgPaint)
                hudBorderPaint.color = primaryColor
                canvas.drawRoundRect(hudRect, 20f, 20f, hudBorderPaint)
                canvas.drawText(hudBadgeText, left + padX, top + 32f, hudTextPaint)
            }
        }
    }

    companion object {
        const val ACTION_START_OR_UPDATE = "com.example.action.EDGE_OVERLAY_UPDATE"
        const val ACTION_STOP = "com.example.action.EDGE_OVERLAY_STOP"
        const val EXTRA_STYLE = "extra_edge_style"
        const val EXTRA_ACCENT_COLOR = "extra_accent_color"
        const val EXTRA_LOW_RAM = "extra_low_ram"
        const val EXTRA_CINEMA_SCENE = "extra_cinema_scene"
        const val EXTRA_CINEMA_AI_AUTO = "extra_cinema_ai_auto"
        const val EXTRA_CRASH_SHAKE = "extra_crash_shake"
        const val EXTRA_DETECTED_APP = "extra_detected_app"

        fun canDrawOverlay(context: Context): Boolean {
            return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                runCatching { Settings.canDrawOverlays(context) }.getOrDefault(false)
            } else {
                true
            }
        }

        fun syncServiceState(
            context: Context,
            enabled: Boolean,
            style: EdgeLightingStyle,
            accentColorArgb: Int,
            lowRamSafe: Boolean,
            cinemaScene: CinemaSceneType = CinemaSceneType.AUTO_STANDARD,
            cinemaAiAuto: Boolean = true,
            crashShakeEnabled: Boolean = true,
            detectedAppLabel: String = "iHome Apple"
        ): Boolean {
            if (!enabled) {
                runCatching {
                    context.stopService(Intent(context, EdgeLightingOverlayService::class.java))
                }
                return true
            }
            if (!canDrawOverlay(context)) return false
            return try {
                val intent = Intent(context, EdgeLightingOverlayService::class.java).apply {
                    action = ACTION_START_OR_UPDATE
                    putExtra(EXTRA_STYLE, style.name)
                    putExtra(EXTRA_ACCENT_COLOR, accentColorArgb)
                    putExtra(EXTRA_LOW_RAM, lowRamSafe)
                    putExtra(EXTRA_CINEMA_SCENE, cinemaScene.name)
                    putExtra(EXTRA_CINEMA_AI_AUTO, cinemaAiAuto)
                    putExtra(EXTRA_CRASH_SHAKE, crashShakeEnabled)
                    putExtra(EXTRA_DETECTED_APP, detectedAppLabel)
                }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    context.startForegroundService(intent)
                } else {
                    context.startService(intent)
                }
                true
            } catch (e: Exception) {
                Log.e(TAG, "Failed to start cross-app edge overlay service", e)
                false
            }
        }
    }
}
