package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.LocalBlindHighContrast
import com.example.ui.theme.LocalLauncherAccentColor
import com.example.ui.theme.TvCyanPrimary
import com.example.ui.theme.TvFocusWhite
import com.example.ui.theme.TvGlassBorder
import com.example.ui.theme.TvGlassSurface
import kotlinx.coroutines.delay

/**
 * Custom fresh icon color-loop animation built from scratch (HSV luminous hue cycling).
 */
@Composable
fun ColorLoopIcon(
    imageVector: ImageVector,
    contentDescription: String?,
    enabled: Boolean,
    modifier: Modifier = Modifier,
    size: Dp = 20.dp,
    phaseOffsetDegrees: Float = 0f,
    fallbackTint: Color = TvCyanPrimary
) {
    val tint = if (enabled) {
        val infiniteTransition = rememberInfiniteTransition(label = "icon_color_loop")
        val hue by infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 5200, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "icon_hue"
        )
        Color.hsv(hue = (hue + phaseOffsetDegrees) % 360f, saturation = 0.72f, value = 1f)
    } else {
        fallbackTint
    }

    Box(
        modifier = modifier
            .size(size + 8.dp)
            .clip(CircleShape)
            .background(
                Brush.radialGradient(
                    colors = listOf(tint.copy(alpha = 0.25f), Color.Transparent)
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = imageVector,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.size(size)
        )
    }
}

/**
 * Smooth one-by-one downward staggered reveal for side/settings menu items.
 */
@Composable
fun StaggeredDownwardItem(
    index: Int,
    visible: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val alphaAnim = remember { Animatable(0f) }
    val offsetYAnim = remember { Animatable(-24f) }

    LaunchedEffect(visible, index) {
        if (visible) {
            delay(index * 45L)
            alphaAnim.animateTo(1f, animationSpec = tween(durationMillis = 210))
        } else {
            alphaAnim.snapTo(0f)
        }
    }
    LaunchedEffect(visible, index) {
        if (visible) {
            delay(index * 45L)
            offsetYAnim.animateTo(
                targetValue = 0f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMediumLow
                )
            )
        } else {
            offsetYAnim.snapTo(-24f)
        }
    }

    Box(
        modifier = modifier.graphicsLayer {
            alpha = alphaAnim.value
            translationY = offsetYAnim.value
        }
    ) {
        content()
    }
}

/**
 * Frosted glass HUD pill button matching the top-right AI / Wi-Fi / Settings pills in the reference TV photo.
 * Automatically switches to solid-black focus box with crisp white border in Blind B&W High Contrast mode.
 */
@Composable
fun TvGlassPillButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isActive: Boolean = false,
    contentPadding: PaddingValues = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
    content: @Composable RowScope.() -> Unit
) {
    val isBlindBw = LocalBlindHighContrast.current
    val accent = LocalLauncherAccentColor.current
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isFocused) 1.07f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "pill_scale"
    )

    Surface(
        modifier = modifier
            .scale(scale)
            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
            .clip(RoundedCornerShape(50))
            .focusable(interactionSource = interactionSource)
            .clickable(interactionSource = interactionSource, indication = null, onClick = onClick),
        shape = RoundedCornerShape(50),
        color = when {
            isBlindBw && isFocused -> Color.Black
            isBlindBw -> Color(0xFF141414)
            isFocused -> accent.copy(alpha = 0.38f)
            isActive -> accent.copy(alpha = 0.28f)
            else -> TvGlassSurface
        },
        border = BorderStroke(
            width = when {
                isBlindBw && isFocused -> 3.dp
                isFocused -> 2.dp
                isBlindBw -> 1.5.dp
                else -> 1.dp
            },
            color = when {
                isBlindBw -> Color.White
                isFocused -> TvFocusWhite
                else -> TvGlassBorder
            }
        )
    ) {
        Row(
            modifier = Modifier.padding(contentPadding),
            verticalAlignment = Alignment.CenterVertically,
            content = content
        )
    }
}

/**
 * Reusable D-pad & touch focusable glass row/card for overlays and compact settings menus.
 * In Blind / Low-Vision mode, uses a solid pure black focus box with bold white border.
 */
@Composable
fun TvFocusableRowCard(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    onFocused: (() -> Unit)? = null,
    selected: Boolean = false,
    contentPadding: PaddingValues = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
    content: @Composable RowScope.() -> Unit
) {
    val isBlindBw = LocalBlindHighContrast.current
    val accent = LocalLauncherAccentColor.current
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isFocused) 1.02f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "row_scale"
    )

    Row(
        modifier = modifier
            .scale(scale)
            .defaultMinSize(minHeight = 48.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(
                when {
                    isBlindBw && isFocused -> Color.Black
                    isBlindBw && selected -> Color(0xFF181818)
                    isBlindBw -> Color(0xFF0D0D0D)
                    isFocused -> accent.copy(alpha = 0.30f)
                    selected -> accent.copy(alpha = 0.20f)
                    else -> Color(0x1EFFFFFF)
                }
            )
            .border(
                width = when {
                    isBlindBw && isFocused -> 3.dp
                    isFocused -> 1.8.dp
                    isBlindBw -> 1.5.dp
                    else -> 1.dp
                },
                color = when {
                    isBlindBw -> Color.White
                    isFocused -> TvFocusWhite
                    selected -> accent.copy(alpha = 0.78f)
                    else -> Color(0x22FFFFFF)
                },
                shape = RoundedCornerShape(14.dp)
            )
            .onFocusChanged { if (it.isFocused) onFocused?.invoke() }
            .focusable(interactionSource = interactionSource)
            .clickable(interactionSource = interactionSource, indication = null, onClick = onClick)
            .padding(contentPadding),
        verticalAlignment = Alignment.CenterVertically,
        content = content
    )
}
