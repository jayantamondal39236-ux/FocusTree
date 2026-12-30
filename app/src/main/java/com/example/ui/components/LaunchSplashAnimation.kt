package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.EaseInOutSine
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.FlameGold
import com.example.ui.theme.LocalAccentPalette
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private data class PollenParticle(
    val angleDeg: Float,
    val distanceFactor: Float,
    val sizeDp: Float,
    val isGold: Boolean,
    val phaseOffset: Float
)

@Composable
fun FocusTreeLaunchSplash(
    onFinished: () -> Unit
) {
    val palette = LocalAccentPalette.current
    val accent = MaterialTheme.colorScheme.primary

    val ringSweep = remember { Animatable(0f) }
    val rippleExpand = remember { Animatable(0f) }
    val stemGrowth = remember { Animatable(0f) }
    val leafBloom = remember { Animatable(0f) }
    val badgeScale = remember { Animatable(0.72f) }
    val titleAlpha = remember { Animatable(0f) }
    val titleOffsetY = remember { Animatable(24f) }
    val taglineAlpha = remember { Animatable(0f) }
    val progressFill = remember { Animatable(0f) }
    val particlesProgress = remember { Animatable(0f) }

    val particles = remember {
        listOf(
            PollenParticle(210f, 0.92f, 3.2f, false, 0.0f),
            PollenParticle(245f, 1.06f, 2.5f, true, 0.2f),
            PollenParticle(278f, 0.98f, 3.6f, false, 0.4f),
            PollenParticle(312f, 1.08f, 2.8f, true, 0.1f),
            PollenParticle(340f, 0.94f, 2.4f, false, 0.35f),
            PollenParticle(185f, 1.02f, 2.6f, true, 0.5f),
            PollenParticle(35f, 0.96f, 2.2f, false, 0.25f),
            PollenParticle(148f, 1.04f, 2.9f, false, 0.45f)
        )
    }

    val infinite = rememberInfiniteTransition(label = "splash_glow")
    val ambientBreath by infinite.animateFloat(
        initialValue = 0.88f,
        targetValue = 1.14f,
        animationSpec = infiniteRepeatable(
            animation = tween(2200, easing = EaseInOutSine),
            repeatMode = RepeatMode.Reverse
        ),
        label = "ambient_breath"
    )
    val shimmerShift by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1400, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "shimmer_shift"
    )

    LaunchedEffect(Unit) {
        launch {
            badgeScale.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessVeryLow
                )
            )
        }
        launch {
            ringSweep.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 2000, easing = FastOutSlowInEasing)
            )
        }
        launch {
            delay(250L)
            rippleExpand.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 2800, easing = FastOutSlowInEasing)
            )
        }
        launch {
            delay(380L)
            stemGrowth.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 1350, easing = FastOutSlowInEasing)
            )
        }
        launch {
            delay(1300L)
            leafBloom.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = 0.58f,
                    stiffness = Spring.StiffnessVeryLow
                )
            )
        }
        launch {
            delay(1650L)
            particlesProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 2250, easing = FastOutSlowInEasing)
            )
        }
        launch {
            delay(1050L)
            titleAlpha.animateTo(1f, animationSpec = tween(950, easing = FastOutSlowInEasing))
        }
        launch {
            delay(1050L)
            titleOffsetY.animateTo(0f, animationSpec = tween(1050, easing = FastOutSlowInEasing))
        }
        launch {
            delay(1850L)
            taglineAlpha.animateTo(1f, animationSpec = tween(900, easing = FastOutSlowInEasing))
        }
        launch {
            progressFill.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 4250, easing = FastOutSlowInEasing)
            )
        }

        delay(4650L)
        onFinished()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg),
        contentAlignment = Alignment.Center
    ) {
        // Breathing ambient radial aurora glow
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(size.width * 0.5f, size.height * 0.44f)
            val baseRadius = size.minDimension * 0.72f * ambientBreath
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        palette.glow.copy(alpha = 0.92f),
                        accent.copy(alpha = 0.16f),
                        Color.Transparent
                    ),
                    center = center,
                    radius = baseRadius
                ),
                radius = baseRadius,
                center = center
            )

            // Secondary subtle golden warmth higher up
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        FlameGold.copy(alpha = 0.10f),
                        Color.Transparent
                    ),
                    center = Offset(size.width * 0.68f, size.height * 0.28f),
                    radius = size.minDimension * 0.45f
                ),
                radius = size.minDimension * 0.45f,
                center = Offset(size.width * 0.68f, size.height * 0.28f)
            )
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 32.dp)
        ) {
            // Animated botanical FocusTree emblem inside glowing sweep ring
            Box(
                modifier = Modifier
                    .size(196.dp)
                    .scale(badgeScale.value),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val center = Offset(size.width / 2f, size.height / 2f)
                    val baseR = size.minDimension * 0.36f

                    // Expanding subtle radar/focus wave rings
                    if (rippleExpand.value > 0.01f) {
                        val r1 = baseR + (size.minDimension * 0.22f * rippleExpand.value)
                        val a1 = (1f - rippleExpand.value) * 0.38f
                        drawCircle(
                            color = accent.copy(alpha = a1),
                            radius = r1,
                            center = center,
                            style = Stroke(width = 1.6.dp.toPx())
                        )

                        val delayed = ((rippleExpand.value - 0.25f) / 0.75f).coerceIn(0f, 1f)
                        if (delayed > 0.01f) {
                            val r2 = baseR + (size.minDimension * 0.16f * delayed)
                            val a2 = (1f - delayed) * 0.28f
                            drawCircle(
                                color = palette.primarySoft.copy(alpha = a2),
                                radius = r2,
                                center = center,
                                style = Stroke(width = 1.2.dp.toPx())
                            )
                        }
                    }

                    // Soft dark glass disc backing
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                palette.container.copy(alpha = 0.92f),
                                Color(0xFF0C120E)
                            ),
                            center = center,
                            radius = baseR
                        ),
                        radius = baseR,
                        center = center
                    )

                    // Subtle faint track ring
                    drawCircle(
                        color = Color.White.copy(alpha = 0.08f),
                        radius = baseR,
                        center = center,
                        style = Stroke(width = 4.dp.toPx())
                    )

                    // Sweeping luminous progress arc
                    if (ringSweep.value > 0.01f) {
                        drawArc(
                            brush = Brush.sweepGradient(
                                colors = listOf(
                                    palette.primarySoft,
                                    accent,
                                    FlameGold,
                                    accent
                                )
                            ),
                            startAngle = -90f,
                            sweepAngle = 360f * ringSweep.value,
                            useCenter = false,
                            topLeft = Offset(center.x - baseR, center.y - baseR),
                            size = Size(baseR * 2, baseR * 2),
                            style = Stroke(width = 4.5.dp.toPx(), cap = StrokeCap.Round)
                        )
                    }

                    // Botanical Tree / Sprout growing inside the ring
                    val s = stemGrowth.value
                    val baseY = center.y + baseR * 0.44f
                    val topY = center.y - baseR * 0.28f
                    val currentTopY = baseY + (topY - baseY) * s

                    if (s > 0.02f) {
                        // Gentle curved main trunk
                        val trunkPath = Path().apply {
                            moveTo(center.x, baseY)
                            quadraticTo(
                                center.x - baseR * 0.05f * s,
                                (baseY + currentTopY) * 0.5f,
                                center.x,
                                currentTopY
                            )
                        }
                        drawPath(
                            path = trunkPath,
                            brush = Brush.verticalGradient(
                                colors = listOf(accent, palette.primarySoft),
                                startY = currentTopY,
                                endY = baseY
                            ),
                            style = Stroke(
                                width = 5.5.dp.toPx(),
                                cap = StrokeCap.Round,
                                join = StrokeJoin.Round
                            )
                        )

                        // Tiny glowing soil mound arc
                        drawArc(
                            color = accent.copy(alpha = 0.55f * s),
                            startAngle = 190f,
                            sweepAngle = 160f,
                            useCenter = false,
                            topLeft = Offset(center.x - baseR * 0.28f, baseY - baseR * 0.04f),
                            size = Size(baseR * 0.56f, baseR * 0.16f),
                            style = Stroke(width = 2.6.dp.toPx(), cap = StrokeCap.Round)
                        )
                    }

                    // Blooming symmetrical botanical leaves + crown bud
                    val b = leafBloom.value.coerceIn(0f, 1.25f)
                    if (b > 0.02f) {
                        val leftLeaf = Path().apply {
                            val attachY = center.y + baseR * 0.12f
                            moveTo(center.x, attachY)
                            quadraticTo(
                                center.x - baseR * 0.34f * b,
                                attachY - baseR * 0.02f,
                                center.x - baseR * 0.38f * b,
                                attachY - baseR * 0.28f * b
                            )
                            quadraticTo(
                                center.x - baseR * 0.12f * b,
                                attachY - baseR * 0.32f * b,
                                center.x,
                                attachY
                            )
                            close()
                        }
                        drawPath(
                            path = leftLeaf,
                            brush = Brush.linearGradient(
                                colors = listOf(palette.primarySoft, accent),
                                start = Offset(center.x - baseR * 0.4f, center.y - baseR * 0.2f),
                                end = Offset(center.x, center.y + baseR * 0.1f)
                            )
                        )

                        val rightLeaf = Path().apply {
                            val attachY = center.y + baseR * 0.04f
                            moveTo(center.x, attachY)
                            quadraticTo(
                                center.x + baseR * 0.36f * b,
                                attachY - baseR * 0.04f,
                                center.x + baseR * 0.40f * b,
                                attachY - baseR * 0.30f * b
                            )
                            quadraticTo(
                                center.x + baseR * 0.12f * b,
                                attachY - baseR * 0.34f * b,
                                center.x,
                                attachY
                            )
                            close()
                        }
                        drawPath(
                            path = rightLeaf,
                            brush = Brush.linearGradient(
                                colors = listOf(accent, palette.primarySoft),
                                start = Offset(center.x, center.y + baseR * 0.04f),
                                end = Offset(center.x + baseR * 0.4f, center.y - baseR * 0.26f)
                            )
                        )

                        // Luminous crown leaf / focus orb at the apex
                        val crownCenter = Offset(center.x, topY - baseR * 0.06f * b)
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    Color.White.copy(alpha = 0.92f),
                                    FlameGold.copy(alpha = 0.85f),
                                    Color.Transparent
                                ),
                                center = crownCenter,
                                radius = baseR * 0.19f * b
                            ),
                            radius = baseR * 0.19f * b,
                            center = crownCenter
                        )
                        drawCircle(
                            color = Color.White,
                            radius = baseR * 0.055f * b,
                            center = crownCenter
                        )
                    }

                    // Rising twinkling pollen sparkles around the crown
                    val p = particlesProgress.value
                    if (p > 0.01f) {
                        particles.forEach { pt ->
                            val localP = ((p - pt.phaseOffset) / (1f - pt.phaseOffset)).coerceIn(0f, 1f)
                            val rad = pt.angleDeg * PI / 180.0
                            val dist = baseR * (pt.distanceFactor + localP * 0.26f)
                            val px = center.x + (cos(rad) * dist).toFloat()
                            val py = center.y + (sin(rad) * dist).toFloat() - localP * 14.dp.toPx()
                            val alpha = sin(localP * PI).toFloat().coerceIn(0f, 1f)
                            drawCircle(
                                color = (if (pt.isGold) FlameGold else accent).copy(alpha = alpha * 0.9f),
                                radius = pt.sizeDp.dp.toPx() * (0.7f + 0.5f * alpha),
                                center = Offset(px, py)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(22.dp))

            // Staggered brand title reveal
            Text(
                text = "FocusTree",
                style = MaterialTheme.typography.displaySmall.copy(
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 1.2.sp,
                    fontSize = 36.sp
                ),
                color = TextPrimary,
                modifier = Modifier.graphicsLayer {
                    alpha = titleAlpha.value
                    translationY = titleOffsetY.value
                }
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = "Study deep  ·  Stay calm",
                style = MaterialTheme.typography.bodyMedium.copy(
                    letterSpacing = 1.6.sp,
                    fontWeight = FontWeight.Medium
                ),
                color = accent.copy(alpha = 0.88f),
                modifier = Modifier.alpha(taglineAlpha.value)
            )
        }

        // Minimalist bottom shimmer progress pill
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 52.dp)
                .width(148.dp)
                .height(4.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(Color.White.copy(alpha = 0.10f))
                .alpha(taglineAlpha.value.coerceAtLeast(0.35f))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(progressFill.value)
                    .height(4.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(
                                accent.copy(alpha = 0.65f + 0.35f * shimmerShift),
                                FlameGold,
                                palette.primarySoft
                            )
                        )
                    )
            )
        }
    }
}
