package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.ChatBubbleOutline
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.data.DayUsageBar
import com.example.data.UsageStatsHelper
import com.example.data.UsageSummaryData
import com.example.ui.components.AppBrandBadge
import com.example.ui.components.formatMinutesCompact
import com.example.ui.theme.DistractingOrange
import com.example.ui.theme.LimeBright
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianSurfaceElevated
import com.example.ui.theme.ObsidianSurfaceHigh
import com.example.ui.theme.OnWhiteButton
import com.example.ui.theme.OthersGrey
import com.example.ui.theme.ProductiveGreen
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun UsageStatsScreen(
    usageSummary: UsageSummaryData,
    onRefreshUsage: (dayOffset: Int) -> Unit,
    onBack: () -> Unit,
    onOpenHelp: () -> Unit
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var selectedDayOffset by remember { mutableStateOf(usageSummary.selectedDayOffset) }

    LaunchedEffect(selectedDayOffset) {
        onRefreshUsage(selectedDayOffset)
    }

    // Immediately re-check Usage Access and reload screen time when returning from Android Settings
    DisposableEffect(lifecycleOwner, selectedDayOffset) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                onRefreshUsage(selectedDayOffset)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    var selectedTab by remember { mutableStateOf("Daily") }
    var selectedFilter by remember { mutableStateOf("All apps") }
    var searchQuery by remember { mutableStateOf("") }
    var widgetMessageShown by remember { mutableStateOf(false) }

    val dateLabel = usageSummary.selectedDateLabel.ifBlank {
        "Today - " + SimpleDateFormat("EEE, d MMM", Locale.US).format(Date())
    }
    val displayTotal = if (selectedTab == "Weekly") usageSummary.weeklyTotalMinutes else usageSummary.totalMinutes
    val displayDist = if (selectedTab == "Weekly") usageSummary.weeklyDistractingMinutes else usageSummary.distractingMinutes
    val displayProd = if (selectedTab == "Weekly") usageSummary.weeklyProductiveMinutes else usageSummary.productiveMinutes
    val displayOthers = if (selectedTab == "Weekly") usageSummary.weeklyOthersMinutes else usageSummary.othersMinutes

    val filteredApps = remember(usageSummary.appItems, selectedFilter, searchQuery) {
        usageSummary.appItems.filter { item ->
            val matchesCat = selectedFilter == "All apps" || item.category == selectedFilter
            val matchesQuery = searchQuery.isBlank() || item.appName.contains(searchQuery, ignoreCase = true)
            matchesCat && matchesQuery
        }
    }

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
        ) {
            // Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("stats_back_button")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = TextPrimary)
                    }
                    Text("Usage Stats", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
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

            // Daily | Weekly tabs matching PDF Page 12
            Row(modifier = Modifier.fillMaxWidth()) {
                listOf("Daily", "Weekly").forEach { tab ->
                    val selected = selectedTab == tab
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clickable { selectedTab = tab }
                            .padding(top = 12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = tab,
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
                            ),
                            color = if (selected) TextPrimary else TextSecondary
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(if (selected) 2.5.dp else 1.dp)
                                .background(if (selected) TextPrimary else ObsidianBorder)
                        )
                    }
                }
            }

            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item {
                    Spacer(modifier = Modifier.height(6.dp))
                    // Filter chips row matching PDF Page 12
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf("All apps", "Distracting", "Productive", "Others").forEach { filter ->
                            val selected = selectedFilter == filter
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (selected) ObsidianSurfaceHigh else ObsidianSurface,
                                modifier = Modifier
                                    .height(48.dp)
                                    .clickable { selectedFilter = filter }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = filter,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (selected) TextPrimary else TextSecondary
                                    )
                                    if (selected && filter == "All apps") {
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Icon(Icons.Filled.Check, contentDescription = null, tint = TextPrimary, modifier = Modifier.size(16.dp))
                                    }
                                }
                            }
                        }
                    }
                }

                // Grant real Usage Access banner when permission not yet granted, or live status pill when granted
                if (!usageSummary.hasUsagePermission) {
                    item {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(18.dp),
                            color = Color(0xFF1A2815)
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        "Enable live device stats",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = LimeBright
                                    )
                                    Text(
                                        "Tap Allow, find FocusTree, turn ON Usage Access, then return here.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextSecondary
                                    )
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Button(
                                    onClick = { UsageStatsHelper.openUsageAccessSettings(context) },
                                    colors = ButtonDefaults.buttonColors(containerColor = LimeBright, contentColor = OnWhiteButton),
                                    modifier = Modifier.height(48.dp)
                                ) {
                                    Text("Allow", style = MaterialTheme.typography.labelLarge)
                                }
                            }
                        }
                    }
                } else {
                    item {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                            color = Color(0xFF142211)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Filled.Check, contentDescription = null, tint = LimeBright, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        "Live device stats active",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = LimeBright
                                    )
                                }
                                IconButton(onClick = { onRefreshUsage(selectedDayOffset) }) {
                                    Icon(Icons.Filled.Refresh, contentDescription = "Refresh stats", tint = LimeBright)
                                }
                            }
                        }
                    }
                }

                // Total time & working Previous / Next day selector
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = {
                                if (selectedDayOffset > -14) selectedDayOffset -= 1
                            },
                            enabled = selectedTab == "Daily" && selectedDayOffset > -14,
                            modifier = Modifier.testTag("stats_prev_day_button")
                        ) {
                            Icon(
                                Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                                contentDescription = "Previous day",
                                tint = if (selectedTab == "Daily" && selectedDayOffset > -14) TextPrimary else TextMuted
                            )
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = formatMinutesCompact(displayTotal),
                                style = MaterialTheme.typography.headlineLarge.copy(fontWeight = FontWeight.Bold),
                                color = TextPrimary
                            )
                            Text(
                                text = if (selectedTab == "Weekly") "This Week Total" else dateLabel,
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary
                            )
                        }
                        IconButton(
                            onClick = {
                                if (selectedDayOffset < 0) selectedDayOffset += 1
                            },
                            enabled = selectedTab == "Daily" && selectedDayOffset < 0,
                            modifier = Modifier.testTag("stats_next_day_button")
                        ) {
                            Icon(
                                Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                contentDescription = "Next day",
                                tint = if (selectedTab == "Daily" && selectedDayOffset < 0) TextPrimary else TextMuted
                            )
                        }
                    }
                }

                // Stacked bar chart — tap any past day bar to jump straight to that day's apps!
                item {
                    StackedUsageBarChart(
                        bars = usageSummary.weeklyBars,
                        selectedDayOffset = if (selectedTab == "Daily") selectedDayOffset else null,
                        onSelectDay = { offset ->
                            if (offset <= 0) {
                                selectedTab = "Daily"
                                selectedDayOffset = offset
                            }
                        }
                    )
                }

                // Category breakdown row matching Daily or Weekly tab
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        StatDotColumn(DistractingOrange, formatMinutesCompact(displayDist), "Distracting")
                        StatDotColumn(ProductiveGreen, formatMinutesCompact(displayProd), "Productive")
                        StatDotColumn(OthersGrey, formatMinutesCompact(displayOthers), "Others")
                    }
                }

                // Search bar matching PDF Page 12
                item {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text("Search apps", color = TextSecondary) },
                        leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null, tint = TextSecondary) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = LimeBright,
                            unfocusedBorderColor = Color.Transparent,
                            focusedContainerColor = ObsidianSurface,
                            unfocusedContainerColor = ObsidianSurface,
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary
                        )
                    )
                }

                items(filteredApps, key = { it.packageName }) { item ->
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        color = ObsidianSurface
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            AppBrandBadge(iconKey = item.iconKey, size = 44.dp)
                            Spacer(modifier = Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(item.appName, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .clip(CircleShape)
                                            .background(
                                                when (item.category) {
                                                    "Distracting" -> DistractingOrange
                                                    "Productive" -> ProductiveGreen
                                                    else -> OthersGrey
                                                }
                                            )
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(item.category, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                                }
                            }
                            Text(
                                text = formatMinutesCompact(item.minutes),
                                style = MaterialTheme.typography.titleSmall,
                                color = TextSecondary
                            )
                        }
                    }
                }

                item { Spacer(modifier = Modifier.height(16.dp)) }
            }

            // Bottom white widget bar matching PDF Page 12
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.navigationBars)
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                shape = RoundedCornerShape(18.dp),
                color = Color.White
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (widgetMessageShown) "Pin from your launcher widgets list" else "Track your usage in home screen",
                        style = MaterialTheme.typography.labelLarge,
                        color = OnWhiteButton,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Button(
                        onClick = { widgetMessageShown = true },
                        shape = RoundedCornerShape(22.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFF1F211E),
                            contentColor = Color.White
                        ),
                        modifier = Modifier.height(48.dp)
                    ) {
                        Text("Add Widget", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
    }
}

@Composable
private fun StackedUsageBarChart(
    bars: List<DayUsageBar>,
    selectedDayOffset: Int?,
    onSelectDay: (Int) -> Unit
) {
    val safeBars = if (bars.size == 7) bars else listOf("M", "T", "W", "T", "F", "S", "S").mapIndexed { idx, it ->
        DayUsageBar(it, idx - 6, 0, 0, 0)
    }
    val maxMinutes = (safeBars.maxOfOrNull { it.distractingMinutes + it.productiveMinutes + it.othersMinutes } ?: 60)
        .coerceAtLeast(120)
    val maxHoursLabel = "${(maxMinutes + 59) / 60}h"
    val midHoursLabel = "${((maxMinutes + 59) / 60) / 2}h"

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(170.dp),
            verticalAlignment = Alignment.Bottom
        ) {
            Column(
                modifier = Modifier
                    .width(28.dp)
                    .height(150.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Text(maxHoursLabel, style = MaterialTheme.typography.labelSmall, color = TextMuted)
                Text(midHoursLabel, style = MaterialTheme.typography.labelSmall, color = TextMuted)
                Text("0h", style = MaterialTheme.typography.labelSmall, color = TextMuted)
            }
            Canvas(
                modifier = Modifier
                    .weight(1f)
                    .height(150.dp)
            ) {
                val h = size.height
                val w = size.width
                // Guide lines
                listOf(0f, 0.5f, 1f).forEach { frac ->
                    val y = h * frac
                    drawLine(
                        color = ObsidianBorder.copy(alpha = 0.55f),
                        start = Offset(0f, y),
                        end = Offset(w, y),
                        strokeWidth = 1.dp.toPx()
                    )
                }

                val colW = w / 7f
                val barW = (colW * 0.52f).coerceAtMost(28.dp.toPx())
                val scaleMax = (((maxMinutes + 59) / 60) * 60).toFloat()

                safeBars.forEachIndexed { idx, bar ->
                    val total = bar.distractingMinutes + bar.productiveMinutes + bar.othersMinutes
                    if (total > 0) {
                        val x = colW * idx + (colW - barW) / 2f
                        var currentBottom = h
                        val dH = (bar.distractingMinutes / scaleMax) * h
                        val pH = (bar.productiveMinutes / scaleMax) * h
                        val oH = (bar.othersMinutes / scaleMax) * h

                        if (dH > 1f) {
                            drawRoundRect(
                                color = DistractingOrange,
                                topLeft = Offset(x, currentBottom - dH),
                                size = Size(barW, dH),
                                cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                            )
                            currentBottom -= dH
                        }
                        if (pH > 1f) {
                            drawRoundRect(
                                color = ProductiveGreen,
                                topLeft = Offset(x, currentBottom - pH),
                                size = Size(barW, pH),
                                cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                            )
                            currentBottom -= pH
                        }
                        if (oH > 1f) {
                            drawRoundRect(
                                color = OthersGrey,
                                topLeft = Offset(x, currentBottom - oH),
                                size = Size(barW, oH),
                                cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                            )
                        }
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 28.dp)
        ) {
            safeBars.forEach { b ->
                val isSelected = selectedDayOffset != null && b.dayOffset == selectedDayOffset
                val isFuture = b.dayOffset > 0
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (isSelected) LimeBright.copy(alpha = 0.16f) else Color.Transparent)
                        .clickable(enabled = !isFuture) { onSelectDay(b.dayOffset) },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = b.dayLabel,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                        ),
                        color = when {
                            isSelected -> LimeBright
                            isFuture -> TextMuted.copy(alpha = 0.45f)
                            else -> TextSecondary
                        },
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                    )
                }
            }
        }
    }
}

@Composable
private fun StatDotColumn(color: Color, value: String, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(12.dp)
                .clip(CircleShape)
                .background(color)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Column {
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold, fontSize = 16.sp),
                color = TextPrimary
            )
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary
            )
        }
    }
}
