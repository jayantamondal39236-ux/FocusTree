package com.example.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.EaseInOutSine
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.components.AnimatedFlameIcon
import com.example.ui.components.AnimatedRollingStreakCount
import com.example.ui.components.SproutAvatar
import com.example.ui.components.formatDurationExact
import com.example.ui.theme.FlameAmber
import com.example.ui.theme.FlameGold
import com.example.ui.theme.LimeBright
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianSurfaceHigh
import com.example.ui.theme.OnWhiteButton
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.sin

private data class EmberParticle(
    val xFraction: Float,
    val radiusDp: Float,
    val phaseOffset: Float,
    val riseFactor: Float
)

@Composable
fun StreakCelebrationScreen(
    streakDays: Int,
    previousStreakDays: Int = 0,
    subtitle: String? = null,
    showDiaryPrompt: Boolean = false,
    sessionSecondsLabel: String? = null,
    onSaveToDiary: (() -> Unit)? = null,
    onContinue: () -> Unit
) {
    val weekDays = listOf("M", "T", "W", "T", "F", "S", "S")
    val activeCount = streakDays.coerceIn(0, 7)

    // Animated rolling streak counter: smoothly transitions from previous streak to new streak
    var displayedStreak by remember { mutableIntStateOf(if (streakDays > previousStreakDays) previousStreakDays else streakDays) }
    val flameScale = remember { Animatable(0.45f) }
    val cardAlpha = remember { Animatable(0f) }
    val ringBurst = remember { Animatable(0f) }
    val accent = MaterialTheme.colorScheme.primary

    val embers = remember {
        listOf(
            EmberParticle(0.24f, 3.2f, 0.0f, 1.0f),
            EmberParticle(0.36f, 2.5f, 0.25f, 0.9f),
            EmberParticle(0.48f, 3.8f, 0.5f, 1.15f),
            EmberParticle(0.62f, 2.8f, 0.12f, 0.95f),
            EmberParticle(0.74f, 3.1f, 0.38f, 1.05f),
            EmberParticle(0.42f, 2.2f, 0.7f, 0.85f),
            EmberParticle(0.58f, 2.6f, 0.82f, 0.92f)
        )
    }

    val infinite = rememberInfiniteTransition(label = "streak_celebration")
    val emberProgress by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(2600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "ember_progress"
    )
    val haloBreath by infinite.animateFloat(
        initialValue = 0.88f,
        targetValue = 1.14f,
        animationSpec = infiniteRepeatable(
            animation = tween(1400, easing = EaseInOutSine),
            repeatMode = RepeatMode.Reverse
        ),
        label = "halo_breath"
    )

    LaunchedEffect(streakDays) {
        launch {
            flameScale.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = 0.46f,
                    stiffness = Spring.StiffnessLow
                )
            )
        }
        launch {
            ringBurst.animateTo(
                targetValue = 1f,
                animationSpec = tween(1200, easing = FastOutSlowInEasing)
            )
        }
        launch {
            delay(200L)
            cardAlpha.animateTo(1f, tween(520, easing = FastOutSlowInEasing))
        }
        if (streakDays > displayedStreak) {
            delay(360L)
            displayedStreak = streakDays
        } else {
            displayedStreak = streakDays
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        // Animated warm fire aurora + rising embers
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(FlameGold.copy(alpha = 0.24f * haloBreath.coerceAtMost(1.1f)), Color.Transparent),
                    center = Offset(size.width * 0.5f, size.height * 0.25f),
                    radius = size.width * 0.68f * haloBreath
                ),
                radius = size.width * 0.68f * haloBreath,
                center = Offset(size.width * 0.5f, size.height * 0.25f)
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(FlameAmber.copy(alpha = 0.16f), Color.Transparent),
                    center = Offset(0f, 0f),
                    radius = size.width * 0.65f
                ),
                radius = size.width * 0.65f,
                center = Offset(0f, 0f)
            )
            // Expanding celebration ring burst around flame
            if (streakDays > 0 && ringBurst.value < 0.99f) {
                val r = (70.dp.toPx()) + (110.dp.toPx() * ringBurst.value)
                drawCircle(
                    color = FlameGold.copy(alpha = (1f - ringBurst.value) * 0.45f),
                    radius = r,
                    center = Offset(size.width * 0.5f, size.height * 0.23f),
                    style = androidx.compose.ui.graphics.drawscope.Stroke(width = 3.dp.toPx())
                )
            }
            // Rising golden ember sparks when streak > 0
            if (streakDays > 0) {
                embers.forEach { e ->
                    val localT = (emberProgress + e.phaseOffset) % 1f
                    val px = size.width * e.xFraction + (sin(localT * PI * 2f).toFloat() * 14.dp.toPx())
                    val py = size.height * 0.34f - (localT * size.height * 0.26f * e.riseFactor)
                    val alpha = sin(localT * PI).toFloat().coerceIn(0f, 1f) * 0.85f
                    drawCircle(
                        color = FlameGold.copy(alpha = alpha),
                        radius = e.radiusDp.dp.toPx(),
                        center = Offset(px, py)
                    )
                }
            }
        }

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

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Box(
                    modifier = Modifier
                        .size(144.dp)
                        .scale(flameScale.value),
                    contentAlignment = Alignment.Center
                ) {
                    AnimatedFlameIcon(
                        isActive = streakDays > 0,
                        size = 138.dp,
                        contentDescription = "Streak flame"
                    )
                }

                AnimatedRollingStreakCount(
                    count = displayedStreak,
                    style = MaterialTheme.typography.displayLarge.copy(
                        fontSize = 68.sp,
                        lineHeight = 72.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    color = TextPrimary
                )

                Text(
                    text = if (streakDays == 0) "Start your streak (Day 0)" else "day streak",
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 23.sp
                    ),
                    color = TextPrimary
                )
                if (!subtitle.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary,
                        textAlign = TextAlign.Center
                    )
                }

                Spacer(modifier = Modifier.height(24.dp))

                // Week strip card with staggered flame pop-in
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .graphicsLayer { alpha = cardAlpha.value },
                    shape = RoundedCornerShape(22.dp),
                    color = ObsidianSurface
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        weekDays.forEachIndexed { idx, day ->
                            val isLit = idx < activeCount
                            val dayScale = remember { Animatable(if (isLit) 0.3f else 1f) }
                            LaunchedEffect(isLit, idx) {
                                if (isLit) {
                                    delay(260L + idx * 85L)
                                    dayScale.animateTo(
                                        1f,
                                        spring(dampingRatio = 0.5f, stiffness = Spring.StiffnessMediumLow)
                                    )
                                }
                            }
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = day,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (isLit) TextPrimary else TextSecondary
                                )
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .scale(dayScale.value)
                                        .clip(CircleShape)
                                        .background(if (isLit) FlameGold.copy(alpha = 0.14f) else ObsidianSurfaceHigh),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (isLit) {
                                        Icon(
                                            imageVector = Icons.Filled.LocalFireDepartment,
                                            contentDescription = "$day completed",
                                            tint = FlameGold,
                                            modifier = Modifier.size(26.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .graphicsLayer { alpha = cardAlpha.value },
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (showDiaryPrompt && onSaveToDiary != null) {
                    // Explicit Yes / No Save-to-Diary prompt after every session
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, accent.copy(alpha = 0.38f), RoundedCornerShape(22.dp)),
                        shape = RoundedCornerShape(22.dp),
                        color = ObsidianSurface
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(accent.copy(alpha = 0.16f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.CameraAlt,
                                        contentDescription = null,
                                        tint = accent,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Save this session to your Diary?",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = TextPrimary
                                    )
                                    Text(
                                        text = "${sessionSecondsLabel ?: "Focus time"} already added to your daily goal. Snap a photo to pin & stamp it!",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextSecondary
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                OutlinedButton(
                                    onClick = onContinue,
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(50.dp)
                                        .testTag("streak_diary_no_button"),
                                    shape = RoundedCornerShape(25.dp),
                                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.25f))
                                ) {
                                    Text(
                                        text = "No",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = TextPrimary
                                    )
                                }
                                Button(
                                    onClick = onSaveToDiary,
                                    modifier = Modifier
                                        .weight(1.3f)
                                        .height(50.dp)
                                        .testTag("streak_save_diary_button"),
                                    shape = RoundedCornerShape(25.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = accent,
                                        contentColor = OnWhiteButton
                                    )
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.CameraAlt,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "Yes, Snap!",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                                    )
                                }
                            }
                        }
                    }
                } else {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(22.dp),
                        color = ObsidianSurface
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(62.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(
                                        Brush.linearGradient(
                                            colors = listOf(Color(0xFFC23A82), Color(0xFFFFB74D))
                                        )
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(
                                        text = "Day $streakDays",
                                        color = Color.White,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    SproutAvatar(size = 36.dp)
                                }
                            }
                            Spacer(modifier = Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "12 AM – 12 AM Streak Rule",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = TextPrimary
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = "Focus 1m+ before midnight every day or streak resets to 0",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary
                                )
                            }
                        }
                    }

                    Button(
                        onClick = onContinue,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(58.dp)
                            .testTag("streak_continue_button"),
                        shape = RoundedCornerShape(30.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color.White,
                            contentColor = OnWhiteButton
                        )
                    ) {
                        Text(
                            text = "Continue",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 17.sp
                            )
                        )
                    }
                }
            }
        }
    }
}

/**
 * Clean Yes / No prompt shown when a user ends a session manually under 1 minute,
 * so every single session offers the choice to snap & pin to Diary or skip directly to Home.
 */
@Composable
fun SessionSaveDiaryDialog(
    focusedSeconds: Int,
    currentStreakDays: Int,
    onYesSnapToDiary: () -> Unit,
    onNoJustFinish: () -> Unit
) {
    val accent = MaterialTheme.colorScheme.primary
    val durationText = formatDurationExact(focusedSeconds)
    AlertDialog(
        onDismissRequest = onNoJustFinish,
        containerColor = ObsidianSurface,
        icon = {
            Box(
                modifier = Modifier
                    .size(54.dp)
                    .clip(CircleShape)
                    .background(accent.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.MenuBook,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(28.dp)
                )
            }
        },
        title = {
            Text(
                text = "Save this session to Diary?",
                color = TextPrimary,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
        },
        text = {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "You focused for $durationText — it's already added to today's goal ring.",
                    color = TextPrimary,
                    style = MaterialTheme.typography.bodyMedium,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = if (focusedSeconds < 60) {
                        "Short sessions under 1 min don't count toward Day ${currentStreakDays + 1} streak yet. Tap No to skip or Yes to snap & pin a photo!"
                    } else {
                        "Tap Yes to snap a photo with your camera, stamp Date, Time & Day $currentStreakDays, and pin it to your Diary."
                    },
                    color = TextSecondary,
                    style = MaterialTheme.typography.bodySmall,
                    textAlign = TextAlign.Center
                )
            }
        },
        confirmButton = {
            Button(
                onClick = onYesSnapToDiary,
                colors = ButtonDefaults.buttonColors(
                    containerColor = LimeBright,
                    contentColor = OnWhiteButton
                ),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.testTag("early_diary_yes_button")
            ) {
                Icon(Icons.Filled.CameraAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Yes, Snap!", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(
                onClick = onNoJustFinish,
                modifier = Modifier.testTag("early_diary_no_button")
            ) {
                Text("No", color = TextSecondary, fontWeight = FontWeight.SemiBold)
            }
        }
    )
}
