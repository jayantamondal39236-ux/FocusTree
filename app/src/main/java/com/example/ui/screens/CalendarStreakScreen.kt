package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.ChatBubbleOutline
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.FocusPreferences
import com.example.data.StreakDayEntity
import com.example.ui.components.AnimatedFlameIcon
import com.example.ui.components.AnimatedRollingStreakCount
import com.example.ui.components.formatMinutesCompact
import com.example.ui.components.timeUntilMidnightLabel
import com.example.ui.theme.FlameGold
import com.example.ui.theme.FreezeBlue
import com.example.ui.theme.LimeBright
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianSurfaceElevated
import com.example.ui.theme.ObsidianSurfaceHigh
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

@Composable
fun CalendarStreakScreen(
    preferences: FocusPreferences,
    streakDays: List<StreakDayEntity>,
    todayFocusSeconds: Int,
    onBack: () -> Unit,
    onOpenHelp: () -> Unit
) {
    BackHandler(onBack = onBack)

    var selectedGranularity by remember { mutableStateOf("Month") }
    var selectedMetric by remember { mutableStateOf("Streak") }
    var monthOffset by remember { mutableIntStateOf(0) }

    val displayCal = remember(monthOffset) {
        Calendar.getInstance().apply {
            set(Calendar.DAY_OF_MONTH, 1)
            add(Calendar.MONTH, monthOffset)
        }
    }
    val todayCal = remember { Calendar.getInstance() }
    val monthTitle = remember(monthOffset) {
        SimpleDateFormat("MMMM yyyy", Locale.US).format(displayCal.time)
    }
    val streakMap = remember(streakDays) { streakDays.associateBy { it.dateKey } }
    val keyFormatter = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US) }

    val daysInMonth = displayCal.getActualMaximum(Calendar.DAY_OF_MONTH)
    // Monday=0 .. Sunday=6
    val firstDayOfWeekOffset = (displayCal.get(Calendar.DAY_OF_WEEK) + 5) % 7

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 560.dp)
                .align(Alignment.TopCenter)
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp, vertical = 8.dp)
        ) {
            // Top bar matching PDF Page 9
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("calendar_back_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = TextPrimary)
                    }
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = if (selectedGranularity == "Month") "This month" else "This ${selectedGranularity.lowercase()}",
                        style = MaterialTheme.typography.titleLarge,
                        color = TextPrimary
                    )
                }
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = ObsidianSurfaceElevated,
                    modifier = Modifier
                        .height(48.dp)
                        .clickable(onClick = onOpenHelp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Filled.ChatBubbleOutline, contentDescription = null, tint = TextPrimary, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Help", color = TextPrimary, style = MaterialTheme.typography.labelLarge)
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Segmented Day | Week | Month
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                color = ObsidianSurface
            ) {
                Row(modifier = Modifier.padding(4.dp)) {
                    listOf("Day", "Week", "Month").forEach { item ->
                        val selected = selectedGranularity == item
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(40.dp)
                                .clip(RoundedCornerShape(20.dp))
                                .background(if (selected) ObsidianSurfaceHigh else Color.Transparent)
                                .clickable { selectedGranularity = item },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = item,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (selected) TextPrimary else TextSecondary
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // Month switcher matching PDF Page 9
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = { monthOffset-- }) {
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Previous month", tint = TextSecondary)
                }
                Text(
                    text = monthTitle,
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = TextPrimary,
                    modifier = Modifier.padding(horizontal = 12.dp)
                )
                IconButton(onClick = { monthOffset++ }) {
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Next month", tint = TextSecondary)
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Goal | Streak filter pills
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                listOf("Goal", "Streak").forEach { metric ->
                    val selected = selectedMetric == metric
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (selected) ObsidianSurfaceHigh else ObsidianSurface,
                        modifier = Modifier
                            .height(48.dp)
                            .clickable { selectedMetric = metric }
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 18.dp)) {
                            Text(
                                text = metric,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (selected) TextPrimary else TextSecondary
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Streak summary card matching PDF Page 9
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                color = ObsidianSurface
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        AnimatedFlameIcon(
                            isActive = preferences.currentStreakDays > 0,
                            size = 64.dp,
                            contentDescription = "Streak"
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            if (selectedMetric == "Streak") {
                                Row(verticalAlignment = Alignment.Bottom) {
                                    AnimatedRollingStreakCount(
                                        count = preferences.currentStreakDays,
                                        style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                                        color = TextPrimary
                                    )
                                    Text(
                                        text = " day streak",
                                        style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                                        color = TextPrimary
                                    )
                                }
                            } else {
                                Text(
                                    text = "${formatMinutesCompact(todayFocusSeconds / 60)} focused",
                                    style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                                    color = TextPrimary
                                )
                            }
                            Text(
                                text = if (selectedMetric == "Streak") {
                                    if (preferences.currentStreakDays == 0) {
                                        "Day 0 · Best ${preferences.bestStreakDays}d • Focus 1m today to start"
                                    } else {
                                        "Best ${preferences.bestStreakDays}d · Resets to 0 if missed"
                                    }
                                } else {
                                    "Daily goal ${formatMinutesCompact(preferences.dailyGoalMinutes)}/day"
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                    val resetsIn = remember { timeUntilMidnightLabel() }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Filled.LocalFireDepartment,
                            contentDescription = null,
                            tint = FlameGold,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "12 AM – 12 AM rule • 1m+ daily • Resets in $resetsIn",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Calendar Grid matching PDF Page 9
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                color = ObsidianSurface
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(modifier = Modifier.fillMaxWidth()) {
                        listOf("M", "T", "W", "T", "F", "S", "S").forEach { d ->
                            Text(
                                text = d,
                                style = MaterialTheme.typography.labelLarge,
                                color = TextSecondary,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(14.dp))

                    val totalCells = firstDayOfWeekOffset + daysInMonth
                    val rows = (totalCells + 6) / 7
                    for (r in 0 until rows) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            for (c in 0 until 7) {
                                val cellIndex = r * 7 + c
                                val dayNum = cellIndex - firstDayOfWeekOffset + 1
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(44.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (dayNum in 1..daysInMonth) {
                                        val cellCal = (displayCal.clone() as Calendar).apply {
                                            set(Calendar.DAY_OF_MONTH, dayNum)
                                        }
                                        val key = keyFormatter.format(cellCal.time)
                                        val entry = streakMap[key]
                                        val isToday = cellCal.get(Calendar.YEAR) == todayCal.get(Calendar.YEAR) &&
                                            cellCal.get(Calendar.DAY_OF_YEAR) == todayCal.get(Calendar.DAY_OF_YEAR)

                                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                            if (entry?.status == "STREAK" || entry?.status == "REPAIRED") {
                                                Icon(
                                                    imageVector = Icons.Filled.LocalFireDepartment,
                                                    contentDescription = "Streak day",
                                                    tint = FlameGold,
                                                    modifier = Modifier.size(22.dp)
                                                )
                                                Text(
                                                    text = "$dayNum",
                                                    style = MaterialTheme.typography.labelSmall.copy(
                                                        fontWeight = FontWeight.Bold
                                                    ),
                                                    color = if (isToday) LimeBright else TextPrimary
                                                )
                                            } else if (entry?.status == "FREEZE") {
                                                Icon(
                                                    imageVector = Icons.Filled.WaterDrop,
                                                    contentDescription = "Freeze used",
                                                    tint = FreezeBlue,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                                Text(
                                                    text = "$dayNum",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = FreezeBlue
                                                )
                                            } else {
                                                Box(
                                                    modifier = Modifier
                                                        .size(30.dp)
                                                        .clip(CircleShape)
                                                        .then(
                                                            if (isToday) Modifier.border(1.5.dp, LimeBright, CircleShape)
                                                            else Modifier
                                                        ),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Text(
                                                        text = "$dayNum",
                                                        style = MaterialTheme.typography.bodyMedium,
                                                        color = if (isToday) LimeBright else TextMuted
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Legend row matching PDF Page 9
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                LegendItem(color = FlameGold, label = "Streak day")
                LegendItem(color = FreezeBlue, label = "Freeze used")
                LegendItem(color = LimeBright, label = "Repaired")
                LegendItem(color = ObsidianBorder, label = "Missed")
            }

            Spacer(modifier = Modifier.height(32.dp))
        }
    }
}

@Composable
private fun LegendItem(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .clip(CircleShape)
                .background(color)
        )
        Spacer(modifier = Modifier.width(5.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
            color = TextSecondary
        )
    }
}
