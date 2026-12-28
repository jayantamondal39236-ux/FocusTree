package com.example.ui.screens

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Block
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.components.AppBrandBadge
import com.example.ui.components.FocusTreeTransparentMark
import com.example.ui.theme.ForestDeep
import com.example.ui.theme.ForestRich
import com.example.ui.theme.LimeBright
import com.example.ui.theme.OnWhiteButton
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

private data class RadarAppNode(
    val iconKey: String,
    val angleDeg: Float,
    val distanceFactor: Float,
    val sizeDp: Float
)

private val radarNodes = listOf(
    RadarAppNode("x", -55f, 0.72f, 44f),
    RadarAppNode("youtube", -8f, 0.76f, 48f),
    RadarAppNode("reddit", 42f, 0.56f, 44f),
    RadarAppNode("facebook", 128f, 0.72f, 46f),
    RadarAppNode("instagram", 180f, 0.78f, 46f),
    RadarAppNode("snapchat", 232f, 0.42f, 42f)
)

@Composable
fun OnboardingRadarScreen(
    onGetStarted: () -> Unit
) {
    val infiniteTransition = rememberInfiniteTransition(label = "radar")
    val sweepAngle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 4400, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "sweep"
    )
    val auraPulse by infiniteTransition.animateFloat(
        initialValue = 0.85f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1600, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "aura_pulse"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF0A2603),
                        ForestRich,
                        Color(0xFF0C2E04),
                        ForestDeep
                    )
                )
            )
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 520.dp)
                .align(Alignment.Center)
                .padding(horizontal = 24.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Spacer(modifier = Modifier.height(14.dp))

            Text(
                text = buildAnnotatedString {
                    withStyle(SpanStyle(color = LimeBright)) { append("Block distractions ") }
                    withStyle(SpanStyle(color = TextPrimary)) { append("and\nstudy better with FocusTree") }
                },
                style = MaterialTheme.typography.headlineLarge.copy(
                    fontSize = 27.sp,
                    lineHeight = 35.sp,
                    fontWeight = FontWeight.SemiBold
                ),
                textAlign = TextAlign.Center
            )

            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp)
                    .aspectRatio(1f),
                contentAlignment = Alignment.Center
            ) {
                val diameterPx = constraints.maxWidth.toFloat()
                // Reserve slight breathing room around the disc so the rotating green aura shines clearly
                val discScale = 0.90f
                val radiusPx = (diameterPx * discScale) / 2f

                // Outer rotating green aura locked in exact angular sync with the sweeping beam
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val center = Offset(size.width / 2f, size.height / 2f)
                    val outerR = size.minDimension / 2f
                    val discR = outerR * discScale

                    // Base soft emerald ambient glow
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                LimeBright.copy(alpha = 0.24f * auraPulse),
                                Color(0xFF287A14).copy(alpha = 0.14f),
                                Color.Transparent
                            ),
                            center = center,
                            radius = outerR
                        ),
                        radius = outerR,
                        center = center
                    )

                    // Rotating outer aura sweep & glowing rim arc synced to beam angle (0° = +X)
                    rotate(degrees = sweepAngle - 90f, pivot = center) {
                        drawCircle(
                            brush = Brush.sweepGradient(
                                0.0f to Color.Transparent,
                                0.62f to Color.Transparent,
                                0.85f to LimeBright.copy(alpha = 0.26f),
                                0.985f to Color(0xFFB7FF6B).copy(alpha = 0.62f),
                                1.0f to Color.Transparent,
                                center = center
                            ),
                            radius = outerR,
                            center = center
                        )
                        drawArc(
                            brush = Brush.sweepGradient(
                                0.0f to Color.Transparent,
                                0.72f to Color.Transparent,
                                0.92f to LimeBright.copy(alpha = 0.55f),
                                0.995f to Color(0xFFD6FF99),
                                1.0f to Color.Transparent,
                                center = center
                            ),
                            startAngle = 0f,
                            sweepAngle = 360f,
                            useCenter = false,
                            topLeft = Offset(center.x - discR, center.y - discR),
                            size = Size(discR * 2f, discR * 2f),
                            style = Stroke(width = 3.5.dp.toPx(), cap = StrokeCap.Round)
                        )
                    }
                }

                // Dark circular radar disc with sweeping neon beam locked to (sweepAngle - 90f)
                Canvas(
                    modifier = Modifier
                        .fillMaxSize(discScale)
                        .clip(CircleShape)
                ) {
                    val center = Offset(size.width / 2f, size.height / 2f)
                    val r = size.minDimension / 2f

                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                Color(0xFF161C14),
                                Color(0xFF0B0E0A),
                                Color(0xFF060806)
                            ),
                            center = center,
                            radius = r
                        ),
                        radius = r,
                        center = center
                    )

                    // Concentric radar rings
                    listOf(0.28f, 0.50f, 0.72f, 0.94f).forEach { factor ->
                        drawCircle(
                            color = Color(0xFF283724),
                            radius = r * factor,
                            center = center,
                            style = Stroke(width = 1.dp.toPx())
                        )
                    }

                    // Crosshair lines
                    drawLine(
                        color = Color(0xFF1F2E1A),
                        start = Offset(center.x, 0f),
                        end = Offset(center.x, size.height),
                        strokeWidth = 1.dp.toPx()
                    )
                    drawLine(
                        color = Color(0xFF1F2E1A),
                        start = Offset(0f, center.y),
                        end = Offset(size.width, center.y),
                        strokeWidth = 1.dp.toPx()
                    )

                    // Sweeping lime wedge + leading laser line (aligned at 0° inside rotation block)
                    rotate(degrees = sweepAngle - 90f, pivot = center) {
                        drawCircle(
                            brush = Brush.sweepGradient(
                                0.0f to Color.Transparent,
                                0.70f to Color.Transparent,
                                0.89f to LimeBright.copy(alpha = 0.22f),
                                0.985f to LimeBright.copy(alpha = 0.62f),
                                1.0f to Color.Transparent,
                                center = center
                            ),
                            radius = r,
                            center = center
                        )
                        drawLine(
                            brush = Brush.horizontalGradient(
                                colors = listOf(
                                    LimeBright.copy(alpha = 0.18f),
                                    LimeBright.copy(alpha = 0.88f),
                                    Color(0xFFD6FF99)
                                ),
                                startX = center.x,
                                endX = size.width
                            ),
                            start = center,
                            end = Offset(size.width, center.y),
                            strokeWidth = 2.6.dp.toPx(),
                            cap = StrokeCap.Round
                        )
                    }
                }

                // Floating distraction app badges with live sweep-triggered BAN/BLOCK overlay
                val beamAngle = ((sweepAngle - 90f) % 360f + 360f) % 360f
                radarNodes.forEach { node ->
                    val nodeAngle = ((node.angleDeg % 360f) + 360f) % 360f
                    // Degrees elapsed since the beam crossed this icon (0° = hitting now, increasing clockwise)
                    val behindDeg = ((beamAngle - nodeAngle) % 360f + 360f) % 360f

                    // Fresh hit flash right as the beam strikes (0..26°)
                    val hitFlash = if (behindDeg <= 26f) 1f - (behindDeg / 26f) else 0f

                    // Ban stamp pops on immediately when beam hits, stays locked for ~155°, fades out before next hit
                    val banStrength = when {
                        behindDeg <= 10f -> (behindDeg / 10f).coerceIn(0f, 1f)
                        behindDeg <= 155f -> 1f
                        behindDeg <= 215f -> 1f - ((behindDeg - 155f) / 60f)
                        else -> 0f
                    }
                    val banPopScale = when {
                        behindDeg <= 12f -> 0.5f + (behindDeg / 12f) * 0.72f
                        behindDeg <= 26f -> 1.22f - ((behindDeg - 12f) / 14f) * 0.22f
                        else -> 1f
                    }

                    val rad = Math.toRadians(node.angleDeg.toDouble())
                    val ox = (cos(rad) * radiusPx * node.distanceFactor).roundToInt()
                    val oy = (sin(rad) * radiusPx * node.distanceFactor).roundToInt()

                    Box(
                        modifier = Modifier
                            .offset { IntOffset(ox, oy) }
                            .scale(1f + hitFlash * 0.16f - banStrength * 0.04f),
                        contentAlignment = Alignment.Center
                    ) {
                        // Green scan ring when beam hits the distraction
                        if (hitFlash > 0.05f) {
                            Box(
                                modifier = Modifier
                                    .size((node.sizeDp + 20f).dp)
                                    .clip(CircleShape)
                                    .background(LimeBright.copy(alpha = 0.34f * hitFlash))
                                    .border(1.5.dp, LimeBright.copy(alpha = 0.85f * hitFlash), CircleShape)
                            )
                        }

                        // Soft coral-red danger halo while banned
                        if (banStrength > 0.05f) {
                            Box(
                                modifier = Modifier
                                    .size((node.sizeDp + 10f).dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFFFF3B30).copy(alpha = 0.20f * banStrength))
                            )
                        }

                        // Base distraction app badge (slightly dimmed when blocked)
                        AppBrandBadge(
                            iconKey = node.iconKey,
                            size = node.sizeDp.dp,
                            modifier = Modifier.alpha(1f - banStrength * 0.45f)
                        )

                        // Bold animated BAN / BLOCK stamp directly over the distraction icon
                        if (banStrength > 0.04f) {
                            Box(
                                modifier = Modifier
                                    .size((node.sizeDp + 2f).dp)
                                    .scale(banPopScale)
                                    .alpha(banStrength)
                                    .clip(CircleShape)
                                    .background(Color(0xFF1A0707).copy(alpha = 0.48f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Block,
                                    contentDescription = "Blocked ${node.iconKey}",
                                    tint = Color(0xFFFF453A),
                                    modifier = Modifier.size((node.sizeDp * 0.96f).dp)
                                )
                            }
                        }
                    }
                }

                // Center FocusTree emblem (exact tree logo with soft pulsing emerald halo)
                Box(
                    modifier = Modifier.size(92.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size((84f + (auraPulse - 0.85f) * 32f).dp)
                            .clip(CircleShape)
                            .background(
                                Brush.radialGradient(
                                    colors = listOf(
                                        LimeBright.copy(alpha = 0.34f * auraPulse),
                                        Color(0xFF132210).copy(alpha = 0.88f),
                                        Color.Transparent
                                    )
                                )
                            )
                    )
                    FocusTreeTransparentMark(size = 76.dp)
                }
            }

            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Button(
                    onClick = onGetStarted,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(58.dp)
                        .testTag("get_started_button"),
                    shape = RoundedCornerShape(30.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color.White,
                        contentColor = OnWhiteButton
                    )
                ) {
                    Text(
                        text = "Get Started",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 17.sp
                        )
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                Text(
                    text = "100% Free • Auto Cloud Backup • Built for Students ❤️",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary.copy(alpha = 0.9f),
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(6.dp))
            }
        }
    }
}
