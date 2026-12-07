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
import com.example.data.EdgeLightingStyle
import kotlin.math.sin

private const val TAG = "EdgeOverlayService"
private const val CHANNEL_ID = "ihome_edge_lighting_channel"
private const val NOTIFICATION_ID = 7041

/**
 * Lightweight cross-app screen-edge underglow overlay service.
 * Draws non-focusable, non-touchable translucent perimeter glow across all apps
 * (including SmartTube) and adapts smoothly when music/audio is playing.
 */
class EdgeLightingOverlayService : Service() {

    private var windowManager: WindowManager? = null
    private var overlayView: EdgeGlowView? = null
    private val mainHandler = Handler(Looper.getMainLooper())
    private var audioManager: AudioManager? = null

    private var style: EdgeLightingStyle = EdgeLightingStyle.DYNAMIC_FOCUS
    private var accentColor: Int = Color.parseColor("#38BDF8")
    private var lowRamSafe: Boolean = false
    private var isRunning = false
    private var frameStep = 0L

    private val tickRunnable = object : Runnable {
        override fun run() {
            if (!isRunning) return
            val musicActive = runCatching { audioManager?.isMusicActive == true }.getOrDefault(false)
            overlayView?.updateFrame(
                step = frameStep++,
                style = style,
                accentColor = accentColor,
                isAudioPlaying = musicActive
            )
            // 24fps on standard TV boxes, 12fps on 1-2 GB low-RAM boxes for zero SmartTube stutter
            val frameDelayMs = if (lowRamSafe) 84L else 42L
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
        lowRamSafe = intent?.getBooleanExtra(EXTRA_LOW_RAM, false) ?: lowRamSafe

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
        removeOverlaySafely()
        super.onDestroy()
    }

    private fun startForegroundSafely() {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val nm = getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    "iHome Apple Edge Lighting",
                    NotificationManager.IMPORTANCE_MIN
                ).apply {
                    description = "Ambient screen-edge underglow across TV apps"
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
                .setContentTitle("iHome Apple Edge Lighting")
                .setContentText("Ambient screen-edge underglow active across TV apps")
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
        private var primaryColor: Int = Color.parseColor("#38BDF8")
        private var secondaryColor: Int = Color.parseColor("#00F5B8")
        private var alphaScale: Float = 0.42f

        fun updateFrame(
            step: Long,
            style: EdgeLightingStyle,
            accentColor: Int,
            isAudioPlaying: Boolean
        ) {
            val phase = (step % 360L).toFloat()
            val pulseWave = ((sin(step * if (isAudioPlaying) 0.24 else 0.08) + 1.0) * 0.5).toFloat()

            alphaScale = if (isAudioPlaying) {
                0.38f + (pulseWave * 0.36f)
            } else {
                0.24f + (pulseWave * 0.20f)
            }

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
            invalidate()
        }

        override fun onDraw(canvas: Canvas) {
            super.onDraw(canvas)
            val w = width.toFloat()
            val h = height.toFloat()
            if (w <= 0f || h <= 0f) return

            val band = (minOf(w, h) * 0.042f).coerceIn(14f, 36f)
            val topAlpha = (alphaScale * 225).toInt().coerceIn(28, 215)
            val bottomAlpha = (alphaScale * 255).toInt().coerceIn(36, 235)

            val topCol = Color.argb(topAlpha, Color.red(primaryColor), Color.green(primaryColor), Color.blue(primaryColor))
            val botCol = Color.argb(bottomAlpha, Color.red(secondaryColor), Color.green(secondaryColor), Color.blue(secondaryColor))

            // Flush 0px outer TV edges
            paint.shader = LinearGradient(0f, 0f, 0f, band, topCol, Color.TRANSPARENT, Shader.TileMode.CLAMP)
            canvas.drawRect(0f, 0f, w, band, paint)

            paint.shader = LinearGradient(0f, h - band * 1.25f, 0f, h, Color.TRANSPARENT, botCol, Shader.TileMode.CLAMP)
            canvas.drawRect(0f, h - band * 1.25f, w, h, paint)

            paint.shader = LinearGradient(0f, 0f, band, 0f, topCol, Color.TRANSPARENT, Shader.TileMode.CLAMP)
            canvas.drawRect(0f, 0f, band, h, paint)

            paint.shader = LinearGradient(w - band, 0f, w, 0f, Color.TRANSPARENT, botCol, Shader.TileMode.CLAMP)
            canvas.drawRect(w - band, 0f, w, h, paint)

            // Crisp luminous perimeter bezel rail right at the outer TV edge
            val railStroke = (minOf(w, h) * 0.0055f).coerceIn(3f, 6f)
            railPaint.strokeWidth = railStroke
            railPaint.shader = LinearGradient(0f, 0f, w, h, primaryColor, secondaryColor, Shader.TileMode.CLAMP)
            val half = railStroke / 2f
            canvas.drawRect(half, half, w - half, h - half, railPaint)
        }
    }

    companion object {
        const val ACTION_START_OR_UPDATE = "com.example.action.EDGE_OVERLAY_UPDATE"
        const val ACTION_STOP = "com.example.action.EDGE_OVERLAY_STOP"
        const val EXTRA_STYLE = "extra_edge_style"
        const val EXTRA_ACCENT_COLOR = "extra_accent_color"
        const val EXTRA_LOW_RAM = "extra_low_ram"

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
            lowRamSafe: Boolean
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
