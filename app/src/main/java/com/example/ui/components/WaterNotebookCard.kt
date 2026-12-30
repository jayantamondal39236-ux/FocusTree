package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.LocalDrink
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.StickyNote2
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.DailyHabitEntity
import com.example.data.FocusPreferences
import com.example.ui.theme.ColorTokens
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianSurfaceHigh
import com.example.ui.theme.OnWhiteButton
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import java.util.Locale
import kotlin.math.ceil

@Composable
fun WaterNotebookSection(
    preferences: FocusPreferences,
    habits: List<DailyHabitEntity>,
    stickyNotesCount: Int,
    diaryCount: Int,
    todayWaterConsumedMl: Int,
    onSetWaterConsumedMl: (Int) -> Unit,
    onSetWaterUnitMode: (String) -> Unit,
    onUpdateBodyMetrics: (weightKg: Int, heightCm: Int) -> Unit,
    onToggleHabit: (DailyHabitEntity) -> Unit,
    onAddHabit: (String) -> Unit,
    onDeleteHabit: (Long) -> Unit,
    onOpenStickyNotes: () -> Unit,
    onOpenDiary: () -> Unit,
    onOpenGames: () -> Unit,
    onOpenSchedule: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val accent = MaterialTheme.colorScheme.primary
    val goalMl = preferences.recommendedWaterMl()
    val isBottleMode = preferences.waterUnitMode.equals("BOTTLE", ignoreCase = true)
    val unitMl = if (isBottleMode) 1000 else 250
    val totalUnits = ceil(goalMl.toDouble() / unitMl.toDouble()).toInt().coerceIn(2, 16)
    val filledUnits = (todayWaterConsumedMl / unitMl).coerceIn(0, totalUnits)
    val remainingUnits = (totalUnits - filledUnits).coerceAtLeast(0)
    val waterProgress by animateFloatAsState(
        targetValue = (todayWaterConsumedMl.toFloat() / goalMl.coerceAtLeast(250).toFloat()).coerceIn(0f, 1f),
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "water_progress"
    )
    val glassesEquivalentTotal = ceil(goalMl.toDouble() / 250.0).toInt().coerceAtLeast(1)
    val glassesEquivalentDone = (todayWaterConsumedMl / 250).coerceIn(0, glassesEquivalentTotal)

    var showCalculatorDialog by remember { mutableStateOf(false) }
    var showAddHabitDialog by remember { mutableStateOf(false) }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Duo Quick Cards matching user's screenshot: Sticky Notes + Diary
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                modifier = Modifier
                    .weight(1f)
                    .clickable {
                        if (preferences.hapticsEnabled) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onOpenStickyNotes()
                    }
                    .testTag("home_sticky_notes_card"),
                shape = RoundedCornerShape(20.dp),
                color = Color(0xFF0E231C),
                border = BorderStroke(1.dp, Color(0xFF1F4C3C))
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color(0xFF184434)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.StickyNote2,
                            contentDescription = "Sticky Notes",
                            tint = Color(0xFF5AE8A8),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "Sticky Notes",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = if (stickyNotesCount > 0) "$stickyNotesCount pinned · Quick" else "Quick reminders",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Surface(
                modifier = Modifier
                    .weight(1f)
                    .clickable {
                        if (preferences.hapticsEnabled) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onOpenDiary()
                    }
                    .testTag("home_diary_card"),
                shape = RoundedCornerShape(20.dp),
                color = Color(0xFF112620),
                border = BorderStroke(1.5.dp, Color(0xFF39D996).copy(alpha = 0.7f))
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color(0xFF423A1C)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.MenuBook,
                            contentDescription = "Focus Diary",
                            tint = Color(0xFFFFD56A),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "Diary",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "$glassesEquivalentDone/$glassesEquivalentTotal water · $diaryCount pics",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFF9EDBC1),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        // Section Label Row ("My Diary · Local Only" + Water Calculator trigger + Games chip)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 2.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .clickable { showCalculatorDialog = true }
                    .padding(vertical = 4.dp, horizontal = 2.dp)
            ) {
                Text(
                    text = "My Diary · Local Only",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = TextSecondary
                )
                Spacer(modifier = Modifier.width(6.dp))
                Icon(
                    imageVector = Icons.Filled.Edit,
                    contentDescription = "Edit hydration calculator",
                    tint = TextSecondary,
                    modifier = Modifier.size(14.dp)
                )
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color(0xFF142A2E),
                    modifier = Modifier
                        .height(34.dp)
                        .clickable { showCalculatorDialog = true }
                        .testTag("water_calculator_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Tune,
                            contentDescription = "Water calculator",
                            tint = Color(0xFF67D4FF),
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "${preferences.userWeightKg}kg",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = Color(0xFFB5EBFF)
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color(0xFF19261E),
                    modifier = Modifier
                        .height(34.dp)
                        .clickable(onClick = onOpenGames)
                        .testTag("notebook_games_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Filled.SportsEsports,
                            contentDescription = "Mind fresh games",
                            tint = accent,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Games",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = accent
                        )
                    }
                }
            }
        }

        // Cream Dotted Notebook Sheet with Colorful Right-Edge Vertical Index Tabs
        Box(modifier = Modifier.fillMaxWidth()) {
            // Right-edge vertical index tabs tucked neatly under/beside the page
            Column(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 26.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalAlignment = Alignment.End
            ) {
                NotebookSideTab("Plan", Color(0xFFDCD2FA), Color(0xFF433273), false, onOpenSchedule)
                NotebookSideTab("Water", Color(0xFFB8DDFB), Color(0xFF174A7A), true) { showCalculatorDialog = true }
                NotebookSideTab("Note", Color(0xFFF8E7A2), Color(0xFF66510D), false, onOpenStickyNotes)
                NotebookSideTab("Pics", Color(0xFFF9C9DA), Color(0xFF6E213D), false, onOpenDiary)
                NotebookSideTab("Game", Color(0xFFC2EBD7), Color(0xFF1C5A3D), false, onOpenGames)
            }

            // Main Cream Dotted Paper Page
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(end = 26.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .background(ColorTokens.CreamPaper)
                    .border(1.dp, Color(0xFFE7DEC9), RoundedCornerShape(24.dp))
            ) {
                // Dotted grid pattern drawn on Canvas
                Canvas(modifier = Modifier.matchParentSize()) {
                    val step = 18.dp.toPx()
                    val r = 1.15.dp.toPx()
                    var y = 14.dp.toPx()
                    while (y < size.height) {
                        var x = 14.dp.toPx()
                        while (x < size.width) {
                            drawCircle(
                                color = ColorTokens.CreamDot.copy(alpha = 0.72f),
                                radius = r,
                                center = Offset(x, y)
                            )
                            x += step
                        }
                        y += step
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // Pale-Blue Interactive Water Tracker Card
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp),
                        color = ColorTokens.WaterCardBg,
                        border = BorderStroke(1.dp, Color(0xFFD7E5F7))
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 14.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            // Header + Glass / Bottle Switch
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = Icons.Filled.LocalDrink,
                                            contentDescription = null,
                                            tint = ColorTokens.WaterBlueDeep,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(5.dp))
                                        Text(
                                            text = "WATER GOAL",
                                            style = MaterialTheme.typography.labelMedium.copy(
                                                fontWeight = FontWeight.ExtraBold,
                                                letterSpacing = 0.8.sp
                                            ),
                                            color = ColorTokens.WaterBlueDeep
                                        )
                                    }
                                    Text(
                                        text = "${formatLiters(goalMl)} · ${preferences.userWeightKg}kg, ${preferences.userHeightCm}cm",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = ColorTokens.InkMuted,
                                        modifier = Modifier.clickable { showCalculatorDialog = true }
                                    )
                                }

                                // Glass (250ml) vs Bottle (1L) pill switcher
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = Color.White,
                                    border = BorderStroke(1.dp, Color(0xFFCDE0F5))
                                ) {
                                    Row(modifier = Modifier.padding(3.dp)) {
                                        UnitToggleChip(
                                            label = "Glass",
                                            selected = !isBottleMode,
                                            onClick = {
                                                if (preferences.hapticsEnabled) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                onSetWaterUnitMode("GLASS")
                                            }
                                        )
                                        UnitToggleChip(
                                            label = "1L",
                                            selected = isBottleMode,
                                            onClick = {
                                                if (preferences.hapticsEnabled) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                onSetWaterUnitMode("BOTTLE")
                                            }
                                        )
                                    }
                                }
                            }

                            // Interactive Grid of Glasses (250ml) or 1L Bottles
                            AnimatedContent(
                                targetState = isBottleMode,
                                label = "water_unit_grid"
                            ) { bottleMode ->
                                val itemsPerRow = if (bottleMode) totalUnits.coerceAtMost(4) else 4
                                val rows = (0 until totalUnits).chunked(itemsPerRow)
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    rows.forEach { rowIndices ->
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceEvenly,
                                            verticalAlignment = Alignment.Bottom
                                        ) {
                                            rowIndices.forEach { idx ->
                                                val itemTargetMl = (idx + 1) * unitMl
                                                val itemStartMl = idx * unitMl
                                                val itemFraction = when {
                                                    todayWaterConsumedMl >= itemTargetMl -> 1f
                                                    todayWaterConsumedMl > itemStartMl ->
                                                        ((todayWaterConsumedMl - itemStartMl).toFloat() / unitMl.toFloat()).coerceIn(0f, 1f)
                                                    else -> 0f
                                                }
                                                WaterVesselButton(
                                                    isBottle = bottleMode,
                                                    fillFraction = itemFraction,
                                                    indexLabel = if (bottleMode) "${idx + 1}L" else null,
                                                    onClick = {
                                                        if (preferences.hapticsEnabled) {
                                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                        }
                                                        val newMl = if (itemFraction >= 1f && todayWaterConsumedMl < itemTargetMl + unitMl) {
                                                            itemStartMl
                                                        } else {
                                                            itemTargetMl.coerceAtMost(goalMl.coerceAtLeast(itemTargetMl))
                                                        }
                                                        onSetWaterConsumedMl(newMl)
                                                    }
                                                )
                                            }
                                            // Keep incomplete last row aligned cleanly
                                            repeat((itemsPerRow - rowIndices.size).coerceAtLeast(0)) {
                                                Spacer(modifier = Modifier.width(48.dp))
                                            }
                                        }
                                    }
                                }
                            }

                            // Water Progress Bar Row (matches user screenshot "0 L =========" & "0 of 8 glasses · 8 to go")
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Text(
                                        text = formatLiters(todayWaterConsumedMl),
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                        color = ColorTokens.WaterBlueDeep
                                    )
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(10.dp)
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(Color.White)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxHeight()
                                                .fillMaxWidth(waterProgress)
                                                .clip(RoundedCornerShape(6.dp))
                                                .background(
                                                    Brush.horizontalGradient(
                                                        colors = listOf(Color(0xFF56B7FF), ColorTokens.WaterBlueDeep)
                                                    )
                                                )
                                        )
                                    }
                                }
                                Text(
                                    text = if (todayWaterConsumedMl >= goalMl) {
                                        "Goal reached! ${formatLiters(todayWaterConsumedMl)} hydrated"
                                    } else {
                                        val unitName = if (isBottleMode) {
                                            if (totalUnits == 1) "bottle" else "bottles"
                                        } else {
                                            if (totalUnits == 1) "glass" else "glasses"
                                        }
                                        "$filledUnits of $totalUnits $unitName · $remainingUnits to go"
                                    },
                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                                    color = if (todayWaterConsumedMl >= goalMl) ColorTokens.WaterBlueDeep else ColorTokens.InkMuted
                                )
                            }
                        }
                    }

                    // Mint-Header DAILY HABITS Checklist Card matching screenshot
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        color = Color(0xFFF1FAF4),
                        border = BorderStroke(1.dp, Color(0xFFC5E8D2))
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(ColorTokens.HabitHeaderBg)
                                    .padding(start = 14.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                val doneCount = habits.count { it.isDone }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = "DAILY HABITS",
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontWeight = FontWeight.Bold,
                                            letterSpacing = 1.1.sp
                                        ),
                                        color = Color(0xFF28583D)
                                    )
                                    if (habits.isNotEmpty()) {
                                        Text(
                                            text = "$doneCount/${habits.size}",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = Color(0xFF3E7857)
                                        )
                                    }
                                }
                                IconButton(
                                    onClick = { showAddHabitDialog = true },
                                    modifier = Modifier.testTag("add_habit_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Add,
                                        contentDescription = "Add daily habit",
                                        tint = Color(0xFF214A33),
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }

                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                habits.forEach { habit ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(10.dp))
                                            .clickable {
                                                if (preferences.hapticsEnabled) {
                                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                }
                                                onToggleHabit(habit)
                                            }
                                            .padding(horizontal = 4.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(22.dp)
                                                .clip(RoundedCornerShape(6.dp))
                                                .background(if (habit.isDone) Color(0xFF2F9E66) else Color.White)
                                                .border(
                                                    width = 1.5.dp,
                                                    color = if (habit.isDone) Color(0xFF2F9E66) else Color(0xFF9EB0A6),
                                                    shape = RoundedCornerShape(6.dp)
                                                ),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            if (habit.isDone) {
                                                Icon(
                                                    imageVector = Icons.Filled.Check,
                                                    contentDescription = "Done",
                                                    tint = Color.White,
                                                    modifier = Modifier.size(14.dp)
                                                )
                                            }
                                        }
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Text(
                                            text = habit.title,
                                            style = MaterialTheme.typography.bodyLarge.copy(
                                                fontWeight = FontWeight.Medium,
                                                textDecoration = if (habit.isDone) TextDecoration.LineThrough else TextDecoration.None
                                            ),
                                            color = if (habit.isDone) ColorTokens.InkMuted else ColorTokens.InkDark,
                                            modifier = Modifier.weight(1f),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        IconButton(
                                            onClick = { onDeleteHabit(habit.id) },
                                            modifier = Modifier.size(32.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.Close,
                                                contentDescription = "Remove habit",
                                                tint = Color(0xFFAAB8B0),
                                                modifier = Modifier.size(14.dp)
                                            )
                                        }
                                    }
                                }
                                if (habits.isEmpty()) {
                                    Text(
                                        text = "Tap + above to add your daily study habits.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = ColorTokens.InkMuted,
                                        modifier = Modifier.padding(8.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Interactive Weight & Height Water Goal Calculator Dialog
    if (showCalculatorDialog) {
        var weight by remember(preferences.userWeightKg) { mutableIntStateOf(preferences.userWeightKg) }
        var height by remember(preferences.userHeightCm) { mutableIntStateOf(preferences.userHeightCm) }
        val previewMl = remember(weight, height) {
            val raw = weight.coerceIn(30, 160) * 33 + ((height.coerceIn(120, 220) - 150).coerceAtLeast(0)) * 5
            ((raw.coerceIn(1500, 4500) + 125) / 250) * 250
        }
        val previewGlasses = ceil(previewMl / 250.0).toInt()
        val previewBottles = previewMl / 1000.0

        AlertDialog(
            onDismissRequest = { showCalculatorDialog = false },
            containerColor = ObsidianSurface,
            title = { Text("Water Goal Calculator", color = TextPrimary, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = Color(0xFF102438),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = formatLiters(previewMl),
                                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.ExtraBold),
                                color = Color(0xFF67D4FF)
                            )
                            Text(
                                text = "$previewGlasses glasses (250ml) · ${String.format(Locale.US, "%.2f", previewBottles)} bottles (1L)",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFFCAE9FB)
                            )
                        }
                    }
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Weight", color = TextSecondary, style = MaterialTheme.typography.labelLarge)
                            Text("$weight kg", color = TextPrimary, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
                        }
                        Slider(
                            value = weight.toFloat(),
                            onValueChange = { weight = it.toInt() },
                            valueRange = 30f..140f,
                            colors = SliderDefaults.colors(
                                thumbColor = Color(0xFF67D4FF),
                                activeTrackColor = Color(0xFF3B9CFF),
                                inactiveTrackColor = ObsidianSurfaceHigh
                            )
                        )
                    }
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Height", color = TextSecondary, style = MaterialTheme.typography.labelLarge)
                            Text("$height cm", color = TextPrimary, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
                        }
                        Slider(
                            value = height.toFloat(),
                            onValueChange = { height = it.toInt() },
                            valueRange = 120f..215f,
                            colors = SliderDefaults.colors(
                                thumbColor = Color(0xFF67D4FF),
                                activeTrackColor = Color(0xFF3B9CFF),
                                inactiveTrackColor = ObsidianSurfaceHigh
                            )
                        )
                    }
                    Text(
                        text = "Tip: Calculated from body weight & height. Resets fresh automatically every morning!",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onUpdateBodyMetrics(weight, height)
                        showCalculatorDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF3B9CFF), contentColor = Color.White)
                ) {
                    Text("Save Goal")
                }
            },
            dismissButton = {
                TextButton(onClick = { showCalculatorDialog = false }) {
                    Text("Cancel", color = TextSecondary)
                }
            }
        )
    }

    // Add Custom Habit Dialog
    if (showAddHabitDialog) {
        var habitTitle by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAddHabitDialog = false },
            containerColor = ObsidianSurface,
            title = { Text("Add Daily Habit", color = TextPrimary) },
            text = {
                OutlinedTextField(
                    value = habitTitle,
                    onValueChange = { habitTitle = it },
                    label = { Text("Habit (e.g., Math practice · 30 min)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (habitTitle.isNotBlank()) {
                            onAddHabit(habitTitle)
                            showAddHabitDialog = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = OnWhiteButton)
                ) {
                    Text("Add")
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddHabitDialog = false }) {
                    Text("Cancel", color = TextSecondary)
                }
            }
        )
    }
}

@Composable
private fun UnitToggleChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = if (selected) ColorTokens.WaterBlue else Color.Transparent,
        modifier = Modifier
            .clickable(onClick = onClick)
            .padding(horizontal = 2.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            color = if (selected) Color.White else ColorTokens.InkMuted,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
        )
    }
}

@Composable
private fun NotebookSideTab(
    label: String,
    bgColor: Color,
    textColor: Color,
    active: Boolean,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .width(if (active) 32.dp else 28.dp)
            .height(54.dp)
            .clip(RoundedCornerShape(topEnd = 10.dp, bottomEnd = 10.dp))
            .background(bgColor)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = if (active) FontWeight.ExtraBold else FontWeight.SemiBold,
                fontSize = 10.sp
            ),
            color = textColor,
            maxLines = 1,
            modifier = Modifier
                .rotate(90f)
                .offset(y = (-1).dp)
        )
    }
}

@Composable
private fun WaterVesselButton(
    isBottle: Boolean,
    fillFraction: Float,
    indexLabel: String?,
    onClick: () -> Unit
) {
    val animatedFill by animateFloatAsState(
        targetValue = fillFraction.coerceIn(0f, 1f),
        animationSpec = spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessMediumLow),
        label = "vessel_fill"
    )
    val scale by animateFloatAsState(
        targetValue = if (fillFraction >= 1f) 1.05f else 1f,
        animationSpec = spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessMedium),
        label = "vessel_scale"
    )

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .scale(scale)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 4.dp, vertical = 4.dp)
    ) {
        Canvas(
            modifier = Modifier.size(
                width = if (isBottle) 42.dp else 44.dp,
                height = if (isBottle) 68.dp else 54.dp
            )
        ) {
            val w = size.width
            val h = size.height

            if (!isBottle) {
                // Classic tapered water glass matching user screenshot
                val glassPath = Path().apply {
                    moveTo(w * 0.14f, h * 0.08f)
                    lineTo(w * 0.86f, h * 0.08f)
                    lineTo(w * 0.74f, h * 0.92f)
                    quadraticTo(w * 0.5f, h * 0.97f, w * 0.26f, h * 0.92f)
                    close()
                }
                drawPath(path = glassPath, color = Color.White)

                if (animatedFill > 0.01f) {
                    val fillTopY = h * (0.94f - 0.80f * animatedFill)
                    clipPath(glassPath) {
                        drawRect(
                            brush = Brush.verticalGradient(
                                colors = listOf(Color(0xFF63C5FF), Color(0xFF2889F0)),
                                startY = fillTopY,
                                endY = h
                            ),
                            topLeft = Offset(0f, fillTopY),
                            size = Size(w, h - fillTopY)
                        )
                        // Subtle highlight wave meniscus
                        drawLine(
                            color = Color.White.copy(alpha = 0.55f),
                            start = Offset(w * 0.16f, fillTopY + 2f),
                            end = Offset(w * 0.84f, fillTopY + 2f),
                            strokeWidth = 3f,
                            cap = StrokeCap.Round
                        )
                        // Gloss reflection stripe
                        drawLine(
                            color = Color.White.copy(alpha = 0.35f),
                            start = Offset(w * 0.28f, fillTopY + 8f),
                            end = Offset(w * 0.33f, h * 0.84f),
                            strokeWidth = 3.5f,
                            cap = StrokeCap.Round
                        )
                    }
                }
                drawPath(
                    path = glassPath,
                    color = if (animatedFill > 0.01f) Color(0xFF398CE0) else Color(0xFFBEC5CE),
                    style = Stroke(width = 2.dp.toPx(), join = StrokeJoin.Round)
                )
            } else {
                // Sleek 1L Water Bottle silhouette
                val capRect = Size(w * 0.36f, h * 0.10f)
                drawRoundRect(
                    color = if (animatedFill > 0.01f) ColorTokens.WaterBlueDeep else Color(0xFFB5BFC9),
                    topLeft = Offset(w * 0.32f, h * 0.03f),
                    size = capRect,
                    cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                )
                val bottlePath = Path().apply {
                    moveTo(w * 0.35f, h * 0.13f)
                    lineTo(w * 0.65f, h * 0.13f)
                    lineTo(w * 0.68f, h * 0.23f)
                    quadraticTo(w * 0.86f, h * 0.28f, w * 0.85f, h * 0.40f)
                    lineTo(w * 0.83f, h * 0.89f)
                    quadraticTo(w * 0.83f, h * 0.96f, w * 0.72f, h * 0.96f)
                    lineTo(w * 0.28f, h * 0.96f)
                    quadraticTo(w * 0.17f, h * 0.96f, w * 0.17f, h * 0.89f)
                    lineTo(w * 0.15f, h * 0.40f)
                    quadraticTo(w * 0.14f, h * 0.28f, w * 0.32f, h * 0.23f)
                    close()
                }
                drawPath(path = bottlePath, color = Color.White)
                if (animatedFill > 0.01f) {
                    val fillTopY = h * (0.95f - 0.73f * animatedFill)
                    clipPath(bottlePath) {
                        drawRect(
                            brush = Brush.verticalGradient(
                                colors = listOf(Color(0xFF66C8FF), ColorTokens.WaterBlueDeep),
                                startY = fillTopY,
                                endY = h
                            ),
                            topLeft = Offset(0f, fillTopY),
                            size = Size(w, h - fillTopY)
                        )
                        drawLine(
                            color = Color.White.copy(alpha = 0.55f),
                            start = Offset(w * 0.20f, fillTopY + 2f),
                            end = Offset(w * 0.80f, fillTopY + 2f),
                            strokeWidth = 3f,
                            cap = StrokeCap.Round
                        )
                    }
                }
                drawPath(
                    path = bottlePath,
                    color = if (animatedFill > 0.01f) Color(0xFF398CE0) else Color(0xFFBEC5CE),
                    style = Stroke(width = 2.dp.toPx(), join = StrokeJoin.Round)
                )
                // Bottle measurement ticks
                listOf(0.45f, 0.62f, 0.79f).forEach { ty ->
                    drawLine(
                        color = if (animatedFill > (0.95f - ty) / 0.73f) Color.White.copy(alpha = 0.55f) else Color(0xFFD5DCE4),
                        start = Offset(w * 0.62f, h * ty),
                        end = Offset(w * 0.76f, h * ty),
                        strokeWidth = 1.6.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }
            }
        }
        if (indexLabel != null) {
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = indexLabel,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, fontSize = 10.sp),
                color = if (fillFraction >= 1f) ColorTokens.WaterBlueDeep else ColorTokens.InkMuted
            )
        }
    }
}

private fun formatLiters(ml: Int): String {
    if (ml <= 0) return "0 L"
    val liters = ml / 1000.0
    return if (ml % 1000 == 0) {
        "${ml / 1000} L"
    } else if (ml % 100 == 0) {
        String.format(Locale.US, "%.1f L", liters)
    } else {
        String.format(Locale.US, "%.2f L", liters)
    }
}
