package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private val SpeedMint = Color(0xFF00F5B8)
private val SpeedCyan = Color(0xFF00D4FF)
private val SpeedTrackDark = Color(0x5264748B)

/**
 * Transparent-background glowing SPEEDTEST gauge icon (background removed)
 * matching the user's reference speedometer graphic.
 */
@Composable
fun SpeedTestGaugeIcon(
    mbps: Float,
    isTesting: Boolean,
    size: Dp = 24.dp,
    modifier: Modifier = Modifier
) {
    val idleTransition = rememberInfiniteTransition(label = "mini_speed_pulse")
    val testingSweep by idleTransition.animateFloat(
        initialValue = 0.25f,
        targetValue = 0.85f,
        animationSpec = infiniteRepeatable(
            animation = tween(900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "mini_sweep"
    )

    val targetFraction = when {
        isTesting -> testingSweep
        mbps > 0f -> (mbps / 300f).coerceIn(0.08f, 1f)
        else -> 0.64f
    }
    val animatedFraction by animateFloatAsState(
        targetValue = targetFraction,
        animationSpec = tween(420, easing = FastOutSlowInEasing),
        label = "mini_needle_frac"
    )

    Canvas(modifier = modifier.size(size)) {
        val stroke = this.size.minDimension * 0.135f
        val inset = stroke * 0.9f
        val arcSize = Size(this.size.width - inset * 2f, this.size.height - inset * 2f)
        val topLeft = Offset(inset, inset)
        val startAngle = 148f
        val totalSweep = 244f
        val activeSweep = totalSweep * animatedFraction

        // Transparent outer background — only crisp track + glowing mint-cyan arc
        drawArc(
            color = SpeedTrackDark,
            startAngle = startAngle,
            sweepAngle = totalSweep,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = stroke, cap = StrokeCap.Round)
        )
        // Soft outer glow
        drawArc(
            brush = Brush.horizontalGradient(listOf(SpeedMint.copy(alpha = 0.35f), SpeedCyan.copy(alpha = 0.35f))),
            startAngle = startAngle,
            sweepAngle = activeSweep,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = stroke * 1.9f, cap = StrokeCap.Round)
        )
        // Crisp foreground mint-to-cyan arc
        drawArc(
            brush = Brush.horizontalGradient(listOf(SpeedMint, SpeedCyan)),
            startAngle = startAngle,
            sweepAngle = activeSweep,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = stroke, cap = StrokeCap.Round)
        )

        // Needle + white center hub
        val cx = this.size.width / 2f
        val cy = this.size.height * 0.56f
        val angleRad = (startAngle + activeSweep) * (PI / 180.0)
        val radius = this.size.minDimension * 0.34f
        val tipX = cx + (cos(angleRad) * radius).toFloat()
        val tipY = cy + (sin(angleRad) * radius).toFloat()

        drawLine(
            color = Color.White,
            start = Offset(cx, cy),
            end = Offset(tipX, tipY),
            strokeWidth = stroke * 0.62f,
            cap = StrokeCap.Round
        )
        drawCircle(
            color = Color(0x99334155),
            radius = stroke * 1.15f,
            center = Offset(cx, cy)
        )
        drawCircle(
            color = Color.White,
            radius = stroke * 0.72f,
            center = Offset(cx, cy)
        )
    }
}

/**
 * Large transparent-background interactive SPEEDTEST speedometer dial (0–300 Mbps)
 * matching the reference speedometer photo with numbered scale ticks and sweeping needle.
 */
@Composable
fun SpeedTestLargeDial(
    mbps: Float,
    isTesting: Boolean,
    modifier: Modifier = Modifier
) {
    val pulseTransition = rememberInfiniteTransition(label = "dial_glow")
    val glowPulse by pulseTransition.animateFloat(
        initialValue = 0.25f,
        targetValue = if (isTesting) 0.55f else 0.36f,
        animationSpec = infiniteRepeatable(
            animation = tween(1200, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "dial_glow_alpha"
    )

    val clampedFraction = (mbps / 300f).coerceIn(0f, 1f)
    val animatedFraction by animateFloatAsState(
        targetValue = clampedFraction,
        animationSpec = tween(durationMillis = 360, easing = FastOutSlowInEasing),
        label = "dial_fraction"
    )

    Canvas(modifier = modifier) {
        val diameter = minOf(size.width, size.height) * 0.86f
        val left = (size.width - diameter) / 2f
        val top = (size.height - diameter) / 2f + diameter * 0.04f
        val strokeWidth = diameter * 0.072f
        val arcTopLeft = Offset(left, top)
        val arcSize = Size(diameter, diameter)
        val startAngle = 148f
        val totalSweep = 244f
        val activeSweep = totalSweep * animatedFraction

        // Unfilled track arc
        drawArc(
            color = Color(0x45525C6E),
            startAngle = startAngle,
            sweepAngle = totalSweep,
            useCenter = false,
            topLeft = arcTopLeft,
            size = arcSize,
            style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
        )

        // Neon glow halo behind active arc
        if (activeSweep > 1f) {
            drawArc(
                brush = Brush.horizontalGradient(
                    colors = listOf(SpeedMint.copy(alpha = glowPulse), SpeedCyan.copy(alpha = glowPulse))
                ),
                startAngle = startAngle,
                sweepAngle = activeSweep,
                useCenter = false,
                topLeft = arcTopLeft,
                size = arcSize,
                style = Stroke(width = strokeWidth * 2.1f, cap = StrokeCap.Round)
            )
            // Solid glowing active arc
            drawArc(
                brush = Brush.horizontalGradient(colors = listOf(SpeedMint, SpeedCyan)),
                startAngle = startAngle,
                sweepAngle = activeSweep,
                useCenter = false,
                topLeft = arcTopLeft,
                size = arcSize,
                style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
            )
        }

        val cx = left + diameter / 2f
        val cy = top + diameter / 2f

        // Scale numbers matching the reference graphic: 0, 40, 80, 100, 140, 180, 220, 260, 300
        val ticks = listOf(0, 40, 80, 100, 140, 180, 220, 260, 300)
        val textRadius = diameter * 0.37f
        val textPaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = android.graphics.Paint.Align.CENTER
            textSize = (diameter * 0.062f).coerceIn(14f, 34f)
            isFakeBoldText = true
        }
        ticks.forEachIndexed { idx, value ->
            val frac = idx.toFloat() / (ticks.size - 1).toFloat()
            val angleRad = (startAngle + totalSweep * frac) * (PI / 180.0)
            val tx = cx + (cos(angleRad) * textRadius).toFloat()
            val ty = cy + (sin(angleRad) * textRadius).toFloat() + textPaint.textSize * 0.35f
            textPaint.color = if (mbps >= value || value == 0) {
                android.graphics.Color.WHITE
            } else {
                android.graphics.Color.argb(150, 148, 163, 184)
            }
            drawContext.canvas.nativeCanvas.drawText(value.toString(), tx, ty, textPaint)
        }

        // Tapered white needle
        val needleAngleRad = (startAngle + activeSweep) * (PI / 180.0)
        val perpAngleRad = needleAngleRad + PI / 2.0
        val tipDist = diameter * 0.31f
        val baseHalf = diameter * 0.026f

        val tip = Offset(
            cx + (cos(needleAngleRad) * tipDist).toFloat(),
            cy + (sin(needleAngleRad) * tipDist).toFloat()
        )
        val baseLeft = Offset(
            cx + (cos(perpAngleRad) * baseHalf).toFloat(),
            cy + (sin(perpAngleRad) * baseHalf).toFloat()
        )
        val baseRight = Offset(
            cx - (cos(perpAngleRad) * baseHalf).toFloat(),
            cy - (sin(perpAngleRad) * baseHalf).toFloat()
        )

        val needlePath = Path().apply {
            moveTo(tip.x, tip.y)
            lineTo(baseLeft.x, baseLeft.y)
            lineTo(baseRight.x, baseRight.y)
            close()
        }
        drawPath(path = needlePath, color = Color.White)

        // Center hub ring + white core
        drawCircle(color = Color(0xFF475569), radius = diameter * 0.088f, center = Offset(cx, cy))
        drawCircle(color = Color.White, radius = diameter * 0.062f, center = Offset(cx, cy))
    }
}
