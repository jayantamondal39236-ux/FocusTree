package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.EaseInOutSine
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import com.example.ui.theme.FlameAmber
import com.example.ui.theme.FlameGold
import com.example.ui.theme.TextMuted
import java.util.Calendar

/**
 * Live animated fire flame with subtle flickering scale, sway, and warm pulsing aura
 * when the streak is active (day >= 1), or a calm dim pulse at Day 0.
 */
@Composable
fun AnimatedFlameIcon(
    isActive: Boolean,
    size: Dp,
    modifier: Modifier = Modifier,
    contentDescription: String? = "Streak flame"
) {
    val infinite = rememberInfiniteTransition(label = "flame_flicker")
    val scaleY by infinite.animateFloat(
        initialValue = if (isActive) 0.94f else 0.98f,
        targetValue = if (isActive) 1.09f else 1.02f,
        animationSpec = infiniteRepeatable(
            animation = tween(if (isActive) 620 else 1800, easing = EaseInOutSine),
            repeatMode = RepeatMode.Reverse
        ),
        label = "flame_scale_y"
    )
    val swayDeg by infinite.animateFloat(
        initialValue = if (isActive) -5f else 0f,
        targetValue = if (isActive) 5f else 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(if (isActive) 860 else 2000, easing = EaseInOutSine),
            repeatMode = RepeatMode.Reverse
        ),
        label = "flame_sway"
    )
    val glowAlpha by infinite.animateFloat(
        initialValue = if (isActive) 0.24f else 0f,
        targetValue = if (isActive) 0.56f else 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(900, easing = EaseInOutSine),
            repeatMode = RepeatMode.Reverse
        ),
        label = "flame_glow"
    )

    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        if (isActive) {
            Canvas(modifier = Modifier.matchParentSize()) {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            FlameGold.copy(alpha = glowAlpha),
                            FlameAmber.copy(alpha = glowAlpha * 0.45f),
                            Color.Transparent
                        )
                    ),
                    radius = this.size.minDimension * 0.68f
                )
            }
        }
        Icon(
            imageVector = Icons.Filled.LocalFireDepartment,
            contentDescription = contentDescription,
            tint = if (isActive) FlameGold else TextMuted,
            modifier = Modifier
                .size(size * 0.88f)
                .graphicsLayer {
                    this.scaleY = scaleY
                    this.scaleX = 1f + (1f - scaleY) * 0.35f
                    rotationZ = swayDeg
                    transformOrigin = TransformOrigin(0.5f, 0.85f)
                }
        )
    }
}

/**
 * Smooth vertical rolling digit transition when a streak counter increments or resets to 0.
 */
@Composable
fun AnimatedRollingStreakCount(
    count: Int,
    style: TextStyle,
    color: Color,
    modifier: Modifier = Modifier,
    format: (Int) -> String = { it.toString() }
) {
    AnimatedContent(
        targetState = count,
        transitionSpec = {
            if (targetState > initialState) {
                (slideInVertically { height -> height } + fadeIn(tween(240))) togetherWith
                    (slideOutVertically { height -> -height } + fadeOut(tween(180)))
            } else {
                (slideInVertically { height -> -height } + fadeIn(tween(240))) togetherWith
                    (slideOutVertically { height -> height } + fadeOut(tween(180)))
            }
        },
        modifier = modifier,
        label = "rolling_streak_count"
    ) { target ->
        Text(
            text = format(target),
            style = style,
            color = color
        )
    }
}

fun formatDurationExact(totalSeconds: Int): String {
    val safe = totalSeconds.coerceAtLeast(0)
    val h = safe / 3600
    val m = (safe % 3600) / 60
    val s = safe % 60
    return when {
        h > 0 && m > 0 -> "${h}h ${m}m"
        h > 0 -> "${h}h"
        m > 0 && s > 0 && m < 10 -> "${m}m ${s}s"
        m > 0 -> "${m}m"
        else -> "${s}s"
    }
}

fun timeUntilMidnightLabel(): String {
    val now = Calendar.getInstance()
    val midnight = (now.clone() as Calendar).apply {
        add(Calendar.DAY_OF_YEAR, 1)
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }
    val diffMins = ((midnight.timeInMillis - now.timeInMillis) / 60_000L).coerceAtLeast(0L)
    val h = diffMins / 60L
    val m = diffMins % 60L
    return when {
        h > 0L -> "${h}h ${m}m"
        else -> "${m}m"
    }
}
