package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.components.AppBrandBadge
import com.example.ui.components.SproutAvatar
import com.example.ui.theme.ForestChipBg
import com.example.ui.theme.LimeBright
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianSurfaceElevated
import com.example.ui.theme.OnWhiteButton
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private val goalOptions = listOf(
    "Crack competitive exams",
    "Deep study & homework",
    "Beat phone scrolling",
    "Build a daily focus habit"
)

private val dailyHourOptions = listOf(
    120 to "2 hours",
    240 to "4 hours",
    360 to "6 hours",
    480 to "8 hours"
)

private val distractionOptions = listOf(
    Triple("ig", "Instagram", "instagram"),
    Triple("yt", "YouTube", "youtube"),
    Triple("fb", "Facebook", "facebook"),
    Triple("reddit", "Reddit", "reddit"),
    Triple("snap", "Snapchat", "snapchat"),
    Triple("x", "X", "x")
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BotIntroScreen(
    onBackToRadar: () -> Unit,
    onAskSprout: (String) -> Unit,
    onFinishOnboarding: (name: String, goal: String, dailyGoalMinutes: Int, selectedApps: Set<String>) -> Unit
) {
    var step by remember { mutableIntStateOf(0) } // 0 = Intro (PDF Page 5), 1..4 = Questions
    var selectedGoal by remember { mutableStateOf(goalOptions[1]) }
    var selectedMinutes by remember { mutableIntStateOf(480) }
    var selectedApps by remember { mutableStateOf(setOf("ig", "yt", "fb", "reddit", "snap", "x")) }
    var userName by remember { mutableStateOf("") }

    BackHandler {
        if (step > 0) step-- else onBackToRadar()
    }

    val infiniteTransition = rememberInfiniteTransition(label = "ring")
    val ringRotation by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 16000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "rotation"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 520.dp)
                .align(Alignment.Center)
                .padding(horizontal = 24.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top bar for question steps
            if (step > 0) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = { step-- },
                        modifier = Modifier.testTag("onboarding_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = TextPrimary
                        )
                    }
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 48.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        (1..4).forEach { idx ->
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(4.dp)
                                    .background(
                                        if (idx <= step) LimeBright else ObsidianBorder,
                                        RoundedCornerShape(4.dp)
                                    )
                            )
                        }
                    }
                }
            } else {
                Spacer(modifier = Modifier.height(24.dp))
            }

            Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                AnimatedContent(targetState = step, label = "onboarding_step") { currentStep ->
                    when (currentStep) {
                        0 -> Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Text(
                                text = "Let's answer a few\nquestions before we focus!",
                                style = MaterialTheme.typography.headlineMedium.copy(
                                    fontSize = 24.sp,
                                    lineHeight = 32.sp,
                                    fontWeight = FontWeight.SemiBold
                                ),
                                color = TextPrimary,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(42.dp))
                            Box(
                                modifier = Modifier.size(270.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Canvas(modifier = Modifier.fillMaxSize()) {
                                    val center = Offset(size.width / 2f, size.height / 2f)
                                    val outerR = size.minDimension / 2f - 4.dp.toPx()
                                    val innerR = size.minDimension * 0.29f

                                    // Inner thin circle matching PDF page 5
                                    drawCircle(
                                        color = ObsidianBorder.copy(alpha = 0.85f),
                                        radius = innerR,
                                        center = center,
                                        style = Stroke(width = 1.dp.toPx())
                                    )

                                    // Outer rotating dotted neon lime circle matching PDF page 5
                                    val dotCount = 112
                                    for (i in 0 until dotCount) {
                                        val angleDeg = (i * (360f / dotCount)) + ringRotation
                                        val rad = angleDeg * PI / 180.0
                                        val x = center.x + (outerR * cos(rad)).toFloat()
                                        val y = center.y + (outerR * sin(rad)).toFloat()
                                        drawCircle(
                                            color = LimeBright.copy(alpha = 0.9f),
                                            radius = 1.6.dp.toPx(),
                                            center = Offset(x, y)
                                        )
                                    }
                                }

                                SproutAvatar(
                                    size = 136.dp,
                                    contentDescription = "Hydrogen AI guide"
                                )
                            }
                            Spacer(modifier = Modifier.height(24.dp))
                            OutlinedButton(
                                onClick = {
                                    onAskSprout("Hi Hydrogen! Please give me a short, friendly welcome intro to FocusTree and explain how all its free features help me study better.")
                                },
                                shape = RoundedCornerShape(24.dp),
                                border = BorderStroke(1.dp, LimeBright.copy(alpha = 0.45f)),
                                modifier = Modifier.testTag("ask_sprout_intro_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.AutoAwesome,
                                    contentDescription = null,
                                    tint = LimeBright,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Ask Hydrogen AI to explain",
                                    color = LimeBright,
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }
                        }

                        1 -> Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .verticalScroll(rememberScrollState()),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            SproutAvatar(size = 64.dp)
                            Spacer(modifier = Modifier.height(14.dp))
                            Text(
                                text = "What brings you to FocusTree?",
                                style = MaterialTheme.typography.headlineMedium,
                                color = TextPrimary,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "I'll personalize your daily focus tips around your goal.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(24.dp))
                            goalOptions.forEach { option ->
                                val selected = option == selectedGoal
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 6.dp)
                                        .clickable { selectedGoal = option },
                                    shape = RoundedCornerShape(18.dp),
                                    color = if (selected) ForestChipBg else ObsidianSurface,
                                    border = BorderStroke(
                                        1.dp,
                                        if (selected) LimeBright else ObsidianBorder
                                    )
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 18.dp, vertical = 18.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = option,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = if (selected) LimeBright else TextPrimary
                                        )
                                        if (selected) {
                                            Icon(
                                                imageVector = Icons.Filled.CheckCircle,
                                                contentDescription = "Selected",
                                                tint = LimeBright
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        2 -> Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            SproutAvatar(size = 64.dp)
                            Spacer(modifier = Modifier.height(14.dp))
                            Text(
                                text = "Daily focus target?",
                                style = MaterialTheme.typography.headlineMedium,
                                color = TextPrimary,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "You can adjust this anytime from your Focus ring.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(24.dp))
                            dailyHourOptions.forEach { (mins, label) ->
                                val selected = mins == selectedMinutes
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 6.dp)
                                        .clickable { selectedMinutes = mins },
                                    shape = RoundedCornerShape(18.dp),
                                    color = if (selected) ForestChipBg else ObsidianSurface,
                                    border = BorderStroke(
                                        1.dp,
                                        if (selected) LimeBright else ObsidianBorder
                                    )
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 18.dp, vertical = 18.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = label,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = if (selected) LimeBright else TextPrimary
                                        )
                                        Text(
                                            text = when (mins) {
                                                120 -> "Starter"
                                                240 -> "Balanced"
                                                360 -> "Focused"
                                                else -> "Topper"
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = if (selected) LimeBright.copy(alpha = 0.8f) else TextSecondary
                                        )
                                    }
                                }
                            }
                        }

                        3 -> Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            SproutAvatar(size = 64.dp)
                            Spacer(modifier = Modifier.height(14.dp))
                            Text(
                                text = "Which apps distract you most?",
                                style = MaterialTheme.typography.headlineMedium,
                                color = TextPrimary,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "We'll pre-select them in Focus Mode for free.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(22.dp))
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                distractionOptions.forEach { (id, name, iconKey) ->
                                    val selected = id in selectedApps
                                    Surface(
                                        shape = RoundedCornerShape(18.dp),
                                        color = if (selected) ForestChipBg else ObsidianSurface,
                                        border = BorderStroke(
                                            1.dp,
                                            if (selected) LimeBright else ObsidianBorder
                                        ),
                                        modifier = Modifier.clickable {
                                            selectedApps = if (selected) selectedApps - id else selectedApps + id
                                        }
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            AppBrandBadge(iconKey = iconKey, size = 28.dp)
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(
                                                text = name,
                                                style = MaterialTheme.typography.labelLarge,
                                                color = if (selected) LimeBright else TextPrimary
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        else -> Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            SproutAvatar(size = 76.dp)
                            Spacer(modifier = Modifier.height(16.dp))
                            Text(
                                text = "What should Hydrogen call you?",
                                style = MaterialTheme.typography.headlineMedium,
                                color = TextPrimary,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "Your initial appears in the top-left profile badge.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(24.dp))
                            OutlinedTextField(
                                value = userName,
                                onValueChange = { userName = it },
                                placeholder = { Text("Enter your name (e.g., Jayanta)", color = TextSecondary) },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("onboarding_name_input"),
                                shape = RoundedCornerShape(18.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = LimeBright,
                                    unfocusedBorderColor = ObsidianBorder,
                                    focusedContainerColor = ObsidianSurfaceElevated,
                                    unfocusedContainerColor = ObsidianSurface,
                                    focusedTextColor = TextPrimary,
                                    unfocusedTextColor = TextPrimary
                                )
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Button(
                onClick = {
                    if (step < 4) {
                        step++
                    } else {
                        onFinishOnboarding(
                            userName.ifBlank { "J" },
                            selectedGoal,
                            selectedMinutes,
                            selectedApps
                        )
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(58.dp)
                    .testTag("bot_intro_continue_button"),
                shape = RoundedCornerShape(30.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color.White,
                    contentColor = OnWhiteButton
                )
            ) {
                Text(
                    text = if (step < 4) "Continue" else "Start Focusing Free",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 17.sp
                    )
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}
