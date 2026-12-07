package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.example.data.AppDestructionAnimation
import com.example.data.LauncherAppItem
import kotlin.math.cos
import kotlin.math.sin

/**
 * 2 Distinct Selectable App Launch Destruction / Dissolve Animations:
 *  1. PARTICLE_DISSOLVE: Monochrome dust particles crumbling and drifting apart smoothly.
 *  2. GLASS_SHATTER: Crisp geometric crystal shards bursting outward before opening the app.
 */
@Composable
fun AppDestructionAnimationOverlay(
    app: LauncherAppItem?,
    animationType: AppDestructionAnimation,
    modifier: Modifier = Modifier
) {
    if (app == null || animationType == AppDestructionAnimation.OFF) return

    val progress = remember(app.id) { Animatable(0f) }
    LaunchedEffect(app.id) {
        progress.snapTo(0f)
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 390, easing = FastOutSlowInEasing)
        )
    }

    val p = progress.value

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = (0.65f * (1f - p * 0.5f)).coerceIn(0f, 0.7f))),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cx = size.width / 2f
            val cy = size.height / 2f
            val maxR = size.minDimension * 0.45f

            when (animationType) {
                AppDestructionAnimation.PARTICLE_DISSOLVE -> {
                    val count = 42
                    for (i in 0 until count) {
                        val angle = (i * 2.39996f) // golden angle distribution
                        val speed = 0.35f + ((i % 7) * 0.11f)
                        val dist = p * maxR * speed
                        val x = cx + cos(angle) * dist
                        val y = cy + sin(angle) * dist - (p * p * 60f)
                        val alpha = (1f - p).coerceIn(0f, 1f)
                        val radius = (10f - (i % 4) * 2f) * (1f - p * 0.45f)
                        drawCircle(
                            color = if (i % 3 == 0) Color.White.copy(alpha = alpha) else Color(0xFFD4D4D4).copy(alpha = alpha * 0.85f),
                            radius = radius.coerceAtLeast(1.5f),
                            center = Offset(x, y)
                        )
                    }
                }

                AppDestructionAnimation.GLASS_SHATTER -> {
                    val shards = 18
                    for (i in 0 until shards) {
                        val angle = (i.toFloat() / shards) * (Math.PI.toFloat() * 2f)
                        val spread = p * maxR * (0.45f + (i % 3) * 0.22f)
                        val sx = cx + cos(angle) * spread
                        val sy = cy + sin(angle) * spread
                        val alpha = (1f - p * 0.92f).coerceIn(0f, 1f)
                        val shardSize = 42f + (i % 4) * 14f

                        rotate(degrees = (i * 27f) + (p * 110f), pivot = Offset(sx, sy)) {
                            val path = Path().apply {
                                moveTo(sx, sy - shardSize * 0.5f)
                                lineTo(sx + shardSize * 0.48f, sy + shardSize * 0.35f)
                                lineTo(sx - shardSize * 0.38f, sy + shardSize * 0.45f)
                                close()
                            }
                            drawPath(
                                path = path,
                                color = if (i % 2 == 0) Color.White.copy(alpha = alpha * 0.85f) else Color(0xFF9E9E9E).copy(alpha = alpha * 0.72f)
                            )
                            drawRect(
                                color = Color.White.copy(alpha = alpha * 0.35f),
                                topLeft = Offset(sx - 4f, sy - 4f),
                                size = Size(8f, 8f)
                            )
                        }
                    }
                }

                AppDestructionAnimation.OFF -> Unit
            }
        }

        Text(
            text = app.label,
            color = Color.White.copy(alpha = (1f - p * 0.85f).coerceIn(0f, 1f)),
            fontSize = (28f + p * 12f).sp,
            fontWeight = FontWeight.Light
        )
    }
}
