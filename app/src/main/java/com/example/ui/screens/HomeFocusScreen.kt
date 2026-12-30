package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.NightsStay
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.border
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Logout
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.StickyNote2
import androidx.compose.foundation.horizontalScroll
import com.example.data.DailyHabitEntity
import com.example.data.FocusPreferences
import com.example.data.ScheduleEntity
import com.example.data.UsageSummaryData
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import com.example.ui.CloudSyncState
import com.example.ui.components.AnimatedFlameIcon
import com.example.ui.components.AnimatedRollingStreakCount
import com.example.ui.components.SproutAvatar
import com.example.ui.components.WaterNotebookSection
import com.example.ui.theme.LocalAccentPalette
import com.example.ui.components.computeStartsInLabel
import com.example.ui.components.formatMinutesCompact
import com.example.ui.components.formatTime12h
import com.example.ui.theme.ColorTokens
import com.example.ui.theme.DistractingOrange
import com.example.ui.theme.FlameAmber
import com.example.ui.theme.FlameGold
import com.example.ui.theme.ForestChipBg
import com.example.ui.theme.LimeAccent
import com.example.ui.theme.LimeBright
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianSurfaceHigh
import com.example.ui.theme.OnWhiteButton
import com.example.ui.theme.OthersGrey
import com.example.ui.theme.PinkAvatar
import com.example.ui.theme.ProductiveGreen
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun HomeFocusScreen(
    preferences: FocusPreferences,
    todayFocusSeconds: Int,
    totalFocusSeconds: Int = 0,
    usageSummary: UsageSummaryData,
    upcomingSchedule: ScheduleEntity?,
    habits: List<DailyHabitEntity> = emptyList(),
    stickyNotesCount: Int = 0,
    diaryCount: Int = 0,
    todayWaterConsumedMl: Int = 0,
    userEmail: String? = null,
    cloudSyncState: CloudSyncState = CloudSyncState.Idle,
    onOpenStartTimerSheet: () -> Unit,
    onOpenStreakCalendar: () -> Unit,
    onOpenUsageStats: () -> Unit,
    onOpenScheduleTab: () -> Unit,
    onOpenAiCoach: (String?) -> Unit,
    onOpenCustomize: () -> Unit = {},
    onOpenDiary: () -> Unit = {},
    onOpenGames: () -> Unit = {},
    onOpenStickyNotes: () -> Unit = {},
    onSetWaterConsumedMl: (Int) -> Unit = {},
    onSetWaterUnitMode: (String) -> Unit = {},
    onUpdateBodyMetrics: (Int, Int) -> Unit = { _, _ -> },
    onToggleHabit: (DailyHabitEntity) -> Unit = {},
    onAddHabit: (String) -> Unit = {},
    onDeleteHabit: (Long) -> Unit = {},
    onUpdateUserName: (String) -> Unit,
    onUpdateDailyGoal: (Int) -> Unit,
    onReplayOnboarding: () -> Unit,
    onSignOut: () -> Unit = {},
    onSignInRequest: (() -> Unit)? = null
) {
    val accentPalette = LocalAccentPalette.current
    val accent = MaterialTheme.colorScheme.primary
    val todayFocusMinutes = (todayFocusSeconds / 60).coerceAtLeast(0)
    val goalMinutes = preferences.dailyGoalMinutes.coerceAtLeast(30)
    val progressTarget = (todayFocusMinutes.toFloat() / goalMinutes.toFloat()).coerceIn(0f, 1f)
    val progress by animateFloatAsState(
        targetValue = progressTarget,
        animationSpec = tween(durationMillis = 950, easing = FastOutSlowInEasing),
        label = "goal_ring_progress"
    )
    val totalMinutesAllTime = (totalFocusSeconds / 60).coerceAtLeast(0)
    val focusLevel = (totalMinutesAllTime / 60) + 1
    val userInitial = preferences.userName.trim()
        .firstOrNull { it.isLetterOrDigit() }
        ?.uppercaseChar()
        ?.toString()

    var showProfileDialog by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
    ) {
        // Subtle dynamic top ambient glow reflecting selected accent theme
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(accentPalette.glow.copy(alpha = 0.78f), Color.Transparent),
                    center = Offset(size.width * 0.5f, size.height * 0.16f),
                    radius = size.width * 0.9f
                ),
                radius = size.width * 0.9f,
                center = Offset(size.width * 0.5f, size.height * 0.16f)
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 560.dp)
                .align(Alignment.TopCenter)
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp)
                .padding(top = 8.dp, bottom = 104.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top bar matching PDF Page 7: Avatar (J), Flame Streak Pill, Right AI Sparkle Button
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF231D20))
                            .clickable { showProfileDialog = true }
                            .testTag("profile_avatar_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(PinkAvatar),
                            contentAlignment = Alignment.Center
                        ) {
                            if (userInitial != null) {
                                Text(
                                    text = userInitial,
                                    color = Color(0xFF3A0F24),
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 17.sp
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Filled.Person,
                                    contentDescription = "Profile",
                                    tint = Color(0xFF3A0F24),
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = Color(0xFF28261B),
                        modifier = Modifier
                            .height(48.dp)
                            .clickable(onClick = onOpenStreakCalendar)
                            .testTag("streak_pill_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            AnimatedFlameIcon(
                                isActive = preferences.currentStreakDays > 0,
                                size = 24.dp,
                                contentDescription = "Streak"
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            AnimatedRollingStreakCount(
                                count = preferences.currentStreakDays,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = TextPrimary
                            )
                        }
                    }

                    // Focus Level XP pill computed honestly from total saved Room focus seconds
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = accentPalette.container,
                        modifier = Modifier
                            .height(40.dp)
                            .clickable(onClick = onOpenStreakCalendar)
                            .testTag("focus_level_pill")
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 12.dp)) {
                            Text(
                                text = "Lv.$focusLevel",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                                color = accent
                            )
                        }
                    }
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(ObsidianSurface)
                            .border(1.dp, Color.White.copy(alpha = 0.12f), CircleShape)
                            .clickable(onClick = onOpenCustomize)
                            .testTag("top_customize_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Palette,
                            contentDescription = "Customize FocusTree",
                            tint = TextPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    // Clean dynamic Hydrogen AI Coach quick button
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(accentPalette.container)
                            .border(1.dp, accent.copy(alpha = 0.45f), CircleShape)
                            .clickable { onOpenAiCoach(null) }
                            .testTag("top_ai_coach_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.AutoAwesome,
                            contentDescription = "Open Hydrogen AI Coach",
                            tint = accent,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Hero Focus Goal Ring matching PDF Page 7
            Box(
                modifier = Modifier
                    .size(228.dp)
                    .clickable(onClick = onOpenStreakCalendar)
                    .testTag("focus_goal_ring"),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val strokeWidth = 22.dp.toPx()
                    val inset = strokeWidth / 2f + 12.dp.toPx()
                    val arcSize = Size(size.width - inset * 2, size.height - inset * 2)
                    val topLeft = Offset(inset, inset)

                    drawArc(
                        color = Color(0xFF272B24),
                        startAngle = 0f,
                        sweepAngle = 360f,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                    )

                    if (progress > 0f) {
                        drawArc(
                            brush = Brush.sweepGradient(
                                colors = listOf(accentPalette.primarySoft, accent, FlameGold, accent)
                            ),
                            startAngle = -90f,
                            sweepAngle = 360f * progress,
                            useCenter = false,
                            topLeft = topLeft,
                            size = arcSize,
                            style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                        )
                    }
                }

                // Glowing lime arrow badge pinned at top of the ring
                Box(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 1.dp)
                        .size(44.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onOpenStartTimerSheet),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(accent),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = "Start focus",
                            tint = OnWhiteButton,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = formatMinutesCompact(todayFocusMinutes),
                        style = MaterialTheme.typography.headlineLarge.copy(
                            fontSize = 36.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        color = TextPrimary
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Focus goal ${formatMinutesCompact(goalMinutes)}/day",
                        style = MaterialTheme.typography.bodyLarge,
                        color = TextSecondary
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // 100% Free Hydrogen AI banner (Gemini Hydrogen online + built-in offline guide)
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onOpenAiCoach(null) }
                    .testTag("hydrogen_ai_banner"),
                shape = RoundedCornerShape(18.dp),
                color = Color.Transparent
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(ColorTokens.ForestCardBg, accentPalette.container, Color(0xFF18221A))
                            )
                        )
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SproutAvatar(size = 38.dp)
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Hydrogen AI",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = TextPrimary
                        )
                        Text(
                            text = "Gemini Hydrogen study coach • Always Free",
                            style = MaterialTheme.typography.bodySmall,
                            color = accent.copy(alpha = 0.9f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = accent.copy(alpha = 0.16f)
                    ) {
                        Text(
                            text = "FREE",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = accent,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = "Ask Hydrogen",
                        tint = TextPrimary
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Quick Studio Action Pills (Games, Diary, Notes, Customize, Sign in)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                StudioQuickPill("Games", Icons.Filled.SportsEsports, Color(0xFF5AE8A8), onOpenGames)
                StudioQuickPill("Diary", Icons.Filled.MenuBook, Color(0xFFFFD56A), onOpenDiary)
                StudioQuickPill("Notes", Icons.Filled.StickyNote2, Color(0xFF67D4FF), onOpenStickyNotes)
                StudioQuickPill("Style", Icons.Filled.Palette, accent, onOpenCustomize)
                if (userEmail == null && onSignInRequest != null) {
                    StudioQuickPill("Sign in", Icons.Filled.CloudUpload, LimeBright, onSignInRequest)
                }
            }

            if (userEmail == null && onSignInRequest != null) {
                Spacer(modifier = Modifier.height(10.dp))
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, accent.copy(alpha = 0.25f), RoundedCornerShape(16.dp))
                        .clickable(onClick = onSignInRequest)
                        .testTag("home_sign_in_banner"),
                    shape = RoundedCornerShape(16.dp),
                    color = accentPalette.container.copy(alpha = 0.55f)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.CloudUpload,
                            contentDescription = "Sign in to back up",
                            tint = accent,
                            modifier = Modifier.size(20.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Saved on this phone only",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = TextPrimary
                            )
                            Text(
                                text = "Sign in anytime — local data stays safe & merges",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = accent
                        ) {
                            Text(
                                text = "Sign in",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = OnWhiteButton,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Screen Time card matching PDF Page 7
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, Color.White.copy(alpha = 0.05f), RoundedCornerShape(20.dp))
                    .clickable(onClick = onOpenUsageStats)
                    .testTag("screen_time_card"),
                shape = RoundedCornerShape(20.dp),
                color = ObsidianSurface
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = formatMinutesCompact(usageSummary.totalMinutes),
                                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                                color = TextPrimary
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = if (usageSummary.hasUsagePermission) "Screen Time" else "Focus Time • Tap for Screen Time",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary
                            )
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = "Open Usage Stats",
                            tint = TextSecondary
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // Multi-segment progress bar (Productive green / Distracting orange / Others grey)
                    val total = usageSummary.totalMinutes.coerceAtLeast(1).toFloat()
                    val prodWeight = if (usageSummary.productiveMinutes > 0) {
                        (usageSummary.productiveMinutes / total).coerceAtLeast(0.06f)
                    } else {
                        0f
                    }
                    val distWeight = (usageSummary.distractingMinutes / total)
                    val othersWeight = (usageSummary.othersMinutes / total)

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(10.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(ObsidianSurfaceHigh),
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        if (prodWeight > 0f) {
                            Box(
                                modifier = Modifier
                                    .weight(prodWeight)
                                    .height(10.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(ProductiveGreen)
                            )
                        }
                        if (distWeight > 0.01f) {
                            Box(
                                modifier = Modifier
                                    .weight(distWeight)
                                    .height(10.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(DistractingOrange)
                            )
                        }
                        if (othersWeight > 0.01f) {
                            Box(
                                modifier = Modifier
                                    .weight(othersWeight)
                                    .height(10.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(OthersGrey)
                            )
                        } else {
                            Spacer(modifier = Modifier.weight((1f - prodWeight - distWeight).coerceAtLeastZero()))
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Upcoming schedule section matching PDF Page 7
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Upcoming schedule",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Medium),
                    color = TextSecondary
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            val schedule = upcomingSchedule
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, Color.White.copy(alpha = 0.05f), RoundedCornerShape(20.dp))
                    .clickable(onClick = onOpenScheduleTab)
                    .testTag("upcoming_schedule_card"),
                shape = RoundedCornerShape(20.dp),
                color = ObsidianSurface
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color(0xFF28261A)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (schedule?.iconKey == "evening") Icons.Filled.NightsStay else Icons.Filled.WbSunny,
                            contentDescription = null,
                            tint = if (schedule?.iconKey == "evening") Color(0xFF90CAF9) else FlameAmber,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        if (schedule != null) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = schedule.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = TextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Box(
                                    modifier = Modifier
                                        .size(6.dp)
                                        .clip(CircleShape)
                                        .background(FlameGold)
                                )
                            }
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "${formatTime12h(schedule.startHour, schedule.startMinute)} - ${formatTime12h(schedule.endHour, schedule.endMinute)}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary
                            )
                        } else {
                            Text(
                                text = "Add a study schedule",
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary
                            )
                            Text(
                                text = "Tap to create daily auto-focus blocks",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        }
                    }

                    if (schedule != null) {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = ObsidianSurfaceHigh
                        ) {
                            Text(
                                text = computeStartsInLabel(schedule),
                                style = MaterialTheme.typography.labelMedium,
                                color = TextPrimary,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Iconic crisp white "Start focus timer" pill button with glowing green circular Play button!
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(68.dp)
                    .clickable(onClick = onOpenStartTimerSheet)
                    .testTag("start_focus_timer_button"),
                shape = RoundedCornerShape(34.dp),
                color = Color.White
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(start = 24.dp, end = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Start focus timer",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontSize = 17.sp,
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = OnWhiteButton
                    )
                    Box(
                        modifier = Modifier
                            .size(width = 76.dp, height = 52.dp)
                            .clip(RoundedCornerShape(26.dp))
                            .background(
                                Brush.radialGradient(
                                    colors = listOf(accentPalette.primarySoft, accent, accentPalette.glow)
                                )
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.PlayArrow,
                            contentDescription = "Play timer",
                            tint = Color.White,
                            modifier = Modifier.size(30.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Scrollable dotted cream notebook with Water Calculator (Glass/1L) + Daily Habits checklist
            WaterNotebookSection(
                preferences = preferences,
                habits = habits,
                stickyNotesCount = stickyNotesCount,
                diaryCount = diaryCount,
                todayWaterConsumedMl = todayWaterConsumedMl,
                onSetWaterConsumedMl = onSetWaterConsumedMl,
                onSetWaterUnitMode = onSetWaterUnitMode,
                onUpdateBodyMetrics = onUpdateBodyMetrics,
                onToggleHabit = onToggleHabit,
                onAddHabit = onAddHabit,
                onDeleteHabit = onDeleteHabit,
                onOpenStickyNotes = onOpenStickyNotes,
                onOpenDiary = onOpenDiary,
                onOpenGames = onOpenGames,
                onOpenSchedule = onOpenScheduleTab
            )
        }
    }

    if (showProfileDialog) {
        var nameInput by remember { mutableStateOf(preferences.userName) }
        var goalInput by remember { mutableStateOf(preferences.dailyGoalMinutes) }
        AlertDialog(
            onDismissRequest = { showProfileDialog = false },
            containerColor = ObsidianSurface,
            title = {
                Text("FocusTree Profile", color = TextPrimary)
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        "100% Free Edition — all features unlocked.",
                        style = MaterialTheme.typography.bodySmall,
                        color = LimeBright
                    )
                    OutlinedTextField(
                        value = nameInput,
                        onValueChange = { nameInput = it },
                        label = { Text("Your name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text(
                        "Daily focus goal: ${formatMinutesCompact(goalInput)}",
                        style = MaterialTheme.typography.labelLarge,
                        color = TextPrimary
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(120, 240, 360, 480).forEach { mins ->
                            val selected = goalInput == mins
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (selected) LimeBright else ObsidianSurfaceHigh,
                                modifier = Modifier.clickable { goalInput = mins }
                            ) {
                                Text(
                                    text = "${mins / 60}h",
                                    color = if (selected) OnWhiteButton else TextPrimary,
                                    style = MaterialTheme.typography.labelMedium,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                )
                            }
                        }
                    }
                    // Google Cloud Backup status row
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = ObsidianSurfaceHigh,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            val (icon, tint, label) = when (cloudSyncState) {
                                CloudSyncState.Synced -> Triple(Icons.Filled.CloudDone, LimeBright, "Backed up to Google")
                                CloudSyncState.Syncing -> Triple(Icons.Filled.CloudSync, FlameGold, "Syncing to Google...")
                                CloudSyncState.LocalOnly -> Triple(Icons.Filled.CloudOff, TextSecondary, "Saved locally on phone")
                                is CloudSyncState.Error -> Triple(Icons.Filled.CloudOff, Color(0xFFFF8A80), "Offline — sync paused")
                                CloudSyncState.Idle -> Triple(Icons.Filled.CloudDone, TextSecondary, "Cloud backup ready")
                            }
                            Icon(imageVector = icon, contentDescription = label, tint = tint, modifier = Modifier.size(20.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(text = label, style = MaterialTheme.typography.labelLarge, color = TextPrimary)
                                if (!userEmail.isNullOrBlank()) {
                                    Text(
                                        text = userEmail,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }

                    if (userEmail == null && onSignInRequest != null) {
                        Button(
                            onClick = {
                                showProfileDialog = false
                                onSignInRequest()
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color.White,
                                contentColor = OnWhiteButton
                            ),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(46.dp)
                                .testTag("profile_sign_in_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.CloudUpload,
                                contentDescription = "Sign in with Google",
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Sign in with Google",
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        TextButton(onClick = {
                            showProfileDialog = false
                            onReplayOnboarding()
                        }) {
                            Text("Replay Intro", color = TextSecondary)
                        }
                        if (userEmail != null && cloudSyncState != CloudSyncState.LocalOnly) {
                            TextButton(
                                onClick = {
                                    showProfileDialog = false
                                    onSignOut()
                                },
                                modifier = Modifier.testTag("sign_out_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Logout,
                                    contentDescription = "Sign out",
                                    tint = Color(0xFFFF8A80),
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Sign out", color = Color(0xFFFF8A80))
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onUpdateUserName(nameInput)
                        onUpdateDailyGoal(goalInput)
                        showProfileDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = LimeBright,
                        contentColor = OnWhiteButton
                    )
                ) {
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { showProfileDialog = false }) {
                    Text("Cancel", color = TextSecondary)
                }
            }
        )
    }
}

private fun Float.coerceAtLeastZero(): Float = if (this > 0.001f) this else 0.001f

@Composable
private fun StudioQuickPill(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    tint: Color,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = ObsidianSurface,
        border = androidx.compose.foundation.BorderStroke(1.dp, tint.copy(alpha = 0.25f)),
        modifier = Modifier
            .height(40.dp)
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 13.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(imageVector = icon, contentDescription = label, tint = tint, modifier = Modifier.size(16.dp))
            Text(text = label, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold), color = TextPrimary)
        }
    }
}
